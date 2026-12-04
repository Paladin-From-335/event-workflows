package com.learn.order.controller;

import com.learn.order.kafka.mapper.OrderEventMapper;
import com.learn.order.kafka.producer.OrderProducer;
import com.learn.order.model.CreateOrderRequest;
import com.learn.order.model.Order;
import com.learn.order.service.OrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController("/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;
    private final OrderProducer orderProducer;
    private final OrderEventMapper orderEventMapper;

    @PostMapping
    public Order createOrder(@Valid @RequestBody CreateOrderRequest request) {
        Order order = orderService.createOrder(request);
        orderProducer.publishOrderCreated(orderEventMapper.toOrderCreated(order));
        orderProducer.publishReserveInventory(orderEventMapper.toReserveInventory(order));
        return order;
    }

    @GetMapping("/{id}")
    public Order getOrderById(@PathVariable Long id) {
        return orderService.getOrderById(id);
    }
}
