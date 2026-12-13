package com.learn.order.controller;

import com.learn.order.kafka.mapper.OrderEventMapper;
import com.learn.order.kafka.producer.OrderProducer;
import com.learn.order.mapper.OrderMapper;
import com.learn.order.model.CreateOrderRequest;
import com.learn.order.model.Order;
import com.learn.order.model.OrderResponse;
import com.learn.order.service.OrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;
    private final OrderProducer orderProducer;
    private final OrderMapper orderMapper;
    private final OrderEventMapper orderEventMapper;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrderResponse createOrder(@Valid @RequestBody CreateOrderRequest request) {
        Order order = orderService.createOrder(request);
        orderProducer.publishOrderCreated(orderEventMapper.toOrderCreated(order));
        orderProducer.publishReserveInventory(orderEventMapper.toReserveInventory(order));
        return orderMapper.toResponse(order);
    }

    @GetMapping("/{id}")
    @ResponseStatus(HttpStatus.OK)
    public OrderResponse getOrder(@PathVariable Long id) {
        return orderMapper.toResponse(orderService.getOrderById(id));
    }
}
