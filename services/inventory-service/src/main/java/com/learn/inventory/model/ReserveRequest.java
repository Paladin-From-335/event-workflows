package com.learn.inventory.model;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.List;

public record ReserveRequest(@NotNull @Positive Long orderId,
                             @NotEmpty List<@NotNull @Valid ReservationItemRequest> items) {
}
