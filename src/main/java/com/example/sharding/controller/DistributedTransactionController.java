package com.example.sharding.controller;

import com.example.sharding.common.Result;
import com.example.sharding.entity.Order;
import com.example.sharding.entity.OrderItem;
import com.example.sharding.service.OrderService;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * 分布式事务（XA）演示
 *
 * - 跨分片下单：传入两个不同奇偶性的 user_id，订单分别落到 ds0、ds1
 * - 触发 forceFail=true，最后一笔下单后抛异常 → 所有分片应一起回滚（XA 强一致）
 *
 * 对比测试：把 OrderService.createOrdersAcrossShards 的 @ShardingSphereTransactionType 注释掉，
 * 再次调用 forceFail=true，会观察到部分分片已经写入而另一部分回滚的脏数据，体现 XA 的必要性。
 */
@RestController
@RequestMapping("/api/tx")
public class DistributedTransactionController {

    @Resource
    private OrderService orderService;

    /**
     * 跨分片创建订单（XA 强一致）
     *
     * 示例：
     *   POST /api/tx/cross-shard?userId1=2&userId2=3&forceFail=false
     *   POST /api/tx/cross-shard?userId1=2&userId2=3&forceFail=true   → 期望全部回滚
     */
    @PostMapping("/cross-shard")
    public Result<List<Order>> createOrdersAcrossShards(@RequestParam Long userId1,
                                                       @RequestParam Long userId2,
                                                       @RequestParam(defaultValue = "false") boolean forceFail) {
        OrderItem template = OrderItem.builder()
                .productId(1001L)
                .productName("XA-Test-Item")
                .quantity(1)
                .price(new BigDecimal("19.90"))
                .build();
        try {
            List<Order> orders = orderService.createOrdersAcrossShards(
                    Arrays.asList(userId1, userId2),
                    Collections.singletonList(template),
                    forceFail);
            return Result.success("XA cross-shard transaction committed", orders);
        } catch (IllegalStateException ex) {
            return Result.error(500, "XA rolled back as expected: " + ex.getMessage());
        }
    }
}
