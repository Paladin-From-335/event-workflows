package com.learn.order.model;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record CreateOrderRequest(@NotEmpty List<@NotNull @Valid OrderItemRequest> items) {
}
