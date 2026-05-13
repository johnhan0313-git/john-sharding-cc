package com.example.sharding.controller;

import com.example.sharding.common.Result;
import com.example.sharding.dto.CreateOrderRequest;
import com.example.sharding.dto.OrderItemDTO;
import com.example.sharding.entity.Order;
import com.example.sharding.entity.OrderItem;
import com.example.sharding.service.OrderService;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    @Resource
    private OrderService orderService;

    @PostMapping
    public Result<Order> createOrder(@RequestBody CreateOrderRequest request) {
        List<OrderItem> items = request.getItems().stream()
                .map(dto -> OrderItem.builder()
                        .productId(dto.getProductId())
                        .productName(dto.getProductName())
                        .quantity(dto.getQuantity())
                        .price(dto.getPrice())
                        .build())
                .collect(Collectors.toList());

        Order order = orderService.createOrder(request.getUserId(), items);
        return Result.success("Order created successfully", order);
    }

    @GetMapping("/{orderId}")
    public Result<Order> getOrder(@PathVariable Long orderId, @RequestParam Long userId) {
        Order order = orderService.getOrderById(orderId, userId);
        if (order == null) {
            return Result.error(404, "Order not found");
        }
        return Result.success(order);
    }

    @GetMapping("/user/{userId}")
    public Result<List<Order>> getUserOrders(@PathVariable Long userId) {
        List<Order> orders = orderService.getOrdersByUserId(userId);
        return Result.success(orders);
    }

    @GetMapping("/{orderId}/items")
    public Result<List<OrderItem>> getOrderItems(@PathVariable Long orderId, @RequestParam Long userId) {
        List<OrderItem> items = orderService.getOrderItems(orderId, userId);
        return Result.success(items);
    }

    @PutMapping("/{orderId}/status")
    public Result<Order> updateOrderStatus(@PathVariable Long orderId,
                                           @RequestParam Long userId,
                                           @RequestParam String status) {
        Order order = orderService.updateOrderStatus(orderId, userId, status);
        if (order == null) {
            return Result.error(404, "Order not found");
        }
        return Result.success("Order status updated successfully", order);
    }
}
