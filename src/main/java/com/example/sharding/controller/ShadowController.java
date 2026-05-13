package com.example.sharding.controller;

import com.example.sharding.common.Result;
import com.example.sharding.entity.Order;
import com.example.sharding.entity.OrderItem;
import com.example.sharding.service.OrderService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * 影子库演示
 *
 * 两种触发方式：
 *   1. 列值匹配（VALUE_MATCH）：user_id 以 9999 开头的插入自动被识别为压测流量，写入影子库。
 *   2. SQL Hint：在 SQL 前加 ShardingSphere 注释 {@code / * SHARDINGSPHERE_HINT: SHADOW=true * /}，
 *      该语句会路由到影子库。5.3.x 开始 Hint 通过 SQL 注释承载，HintManager 不再提供 setShadow(..)。
 */
@RestController
@RequestMapping("/api/shadow")
public class ShadowController {

    private static final String SHADOW_HINT = "/* SHARDINGSPHERE_HINT: SHADOW=true */ ";

    @Resource
    private OrderService orderService;

    @Resource
    private JdbcTemplate jdbcTemplate;

    /**
     * 列值匹配方式：user_id 以 9999 开头，规则会自动识别为压测流量。
     * 调用时传入例如 userId=99990001 即可。
     */
    @PostMapping("/orders/value-match")
    public Result<Order> createOrderByValueMatch(@RequestParam Long userId,
                                                 @RequestParam(defaultValue = "STRESS-TEST") String productName,
                                                 @RequestParam(defaultValue = "1") Integer quantity,
                                                 @RequestParam(defaultValue = "9.9") BigDecimal price) {
        if (userId == null || !String.valueOf(userId).startsWith("9999")) {
            return Result.error(400, "userId 必须以 9999 开头才会被识别为压测流量");
        }
        OrderItem item = OrderItem.builder()
                .productId(0L)
                .productName(productName)
                .quantity(quantity)
                .price(price)
                .build();
        Order order = orderService.createOrder(userId, Collections.singletonList(item));
        return Result.success("Shadow order created via VALUE_MATCH", order);
    }

    /**
     * SQL Hint 方式：通过 ShardingSphere 注释让这条 SQL 走影子库。
     * 例：{@code / * SHARDINGSPHERE_HINT: SHADOW=true * / SELECT * FROM t_order WHERE ... }
     */
    @GetMapping("/orders/hint")
    public Result<List<Map<String, Object>>> listShadowOrdersByHint(@RequestParam Long userId) {
        String sql = SHADOW_HINT
                + "SELECT order_id, user_id, order_no, total_amount, status "
                + "FROM t_order WHERE user_id = ? AND deleted = 0";
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql, userId);
        return Result.success("Shadow rows fetched via SQL hint", rows);
    }

    /**
     * SQL Hint 方式（写入）：演示通过注释把一次 INSERT 路由到影子库。
     * 这里直接走 JDBC，绕过 MyBatis-Plus，这样注释才能作为 SQL 前缀到达 ShardingSphere 解析器。
     */
    @PostMapping("/orders/hint")
    public Result<Void> insertOrderByHint(@RequestParam Long userId,
                                          @RequestParam Long orderId,
                                          @RequestParam(defaultValue = "STRESS-TEST") String orderNo,
                                          @RequestParam(defaultValue = "9.90") BigDecimal totalAmount) {
        String sql = SHADOW_HINT
                + "INSERT INTO t_order(order_id, user_id, order_no, total_amount, status, "
                + "create_time, update_time, deleted) "
                + "VALUES(?, ?, ?, ?, 'PENDING', NOW(), NOW(), 0)";
        jdbcTemplate.update(sql, orderId, userId, orderNo, totalAmount);
        return Result.success("Shadow insert issued via SQL hint", null);
    }
}
