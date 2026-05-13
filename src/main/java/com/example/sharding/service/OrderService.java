package com.example.sharding.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.sharding.entity.Order;
import com.example.sharding.entity.OrderItem;
import com.example.sharding.mapper.OrderItemMapper;
import com.example.sharding.mapper.OrderMapper;
import org.apache.shardingsphere.transaction.api.TransactionType;
import org.apache.shardingsphere.transaction.core.TransactionTypeHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class OrderService {

    @Resource
    private OrderMapper orderMapper;

    @Resource
    private OrderItemMapper orderItemMapper;

    @Transactional(rollbackFor = Exception.class)
    public Order createOrder(Long userId, List<OrderItem> items) {
        // 创建订单
        Order order = Order.builder()
                .userId(userId)
                .orderNo(UUID.randomUUID().toString().replace("-", ""))
                .totalAmount(calculateTotalAmount(items))
                .status("PENDING")
                .createTime(LocalDateTime.now())
                .updateTime(LocalDateTime.now())
                .deleted(0)
                .build();

        orderMapper.insert(order);

        // 创建订单详情
        for (OrderItem item : items) {
            item.setOrderId(order.getOrderId());
            item.setUserId(userId);
            item.setSubtotal(item.getPrice().multiply(new BigDecimal(item.getQuantity())));
            item.setCreateTime(LocalDateTime.now());
            item.setUpdateTime(LocalDateTime.now());
            item.setDeleted(0);
            orderItemMapper.insert(item);
        }

        return order;
    }

    /**
     * 跨分片分布式事务（XA）：一次性给多个 user 创建订单。
     * 不同 user_id 会落到不同物理库，必须使用 XA 才能保证全部成功或全部回滚。
     *
     * 5.3.x 已不再提供 @ShardingSphereTransactionType 注解，
     * 通过 TransactionTypeHolder.set(XA) 在事务开启前切换事务类型。
     *
     * 触发回滚：当 forceFail = true 时，最后一笔订单插入后抛异常，所有分片应一起回滚。
     */
    @Transactional(rollbackFor = Exception.class)
    public List<Order> createOrdersAcrossShards(List<Long> userIds, List<OrderItem> items, boolean forceFail) {
        TransactionTypeHolder.set(TransactionType.XA);
        try {
            List<Order> orders = new ArrayList<>();
            for (Long userId : userIds) {
                List<OrderItem> shardItems = new ArrayList<>();
                for (OrderItem template : items) {
                    shardItems.add(OrderItem.builder()
                            .productId(template.getProductId())
                            .productName(template.getProductName())
                            .quantity(template.getQuantity())
                            .price(template.getPrice())
                            .build());
                }
                orders.add(createOrder(userId, shardItems));
            }
            if (forceFail) {
                throw new IllegalStateException("Simulated cross-shard failure → XA rollback");
            }
            return orders;
        } finally {
            TransactionTypeHolder.clear();
        }
    }

    public Order getOrderById(Long orderId, Long userId) {
        return orderMapper.selectOne(new LambdaQueryWrapper<Order>()
                .eq(Order::getOrderId, orderId)
                .eq(Order::getUserId, userId)
                .eq(Order::getDeleted, 0));
    }

    public List<Order> getOrdersByUserId(Long userId) {
        return orderMapper.selectList(new LambdaQueryWrapper<Order>()
                .eq(Order::getUserId, userId)
                .eq(Order::getDeleted, 0)
                .orderByDesc(Order::getCreateTime));
    }

    public List<OrderItem> getOrderItems(Long orderId, Long userId) {
        return orderItemMapper.selectList(new LambdaQueryWrapper<OrderItem>()
                .eq(OrderItem::getOrderId, orderId)
                .eq(OrderItem::getUserId, userId)
                .eq(OrderItem::getDeleted, 0));
    }

    public Order updateOrderStatus(Long orderId, Long userId, String status) {
        Order order = getOrderById(orderId, userId);
        if (order != null) {
            order.setStatus(status);
            order.setUpdateTime(LocalDateTime.now());
            orderMapper.updateById(order);
        }
        return order;
    }

    private BigDecimal calculateTotalAmount(List<OrderItem> items) {
        return items.stream()
                .map(item -> item.getPrice().multiply(new BigDecimal(item.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
