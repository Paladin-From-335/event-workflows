package com.learn.inventory.kafka.mapper;

import com.eventworkflows.contracts.commands.ReserveInventory;
import com.learn.inventory.model.ReservationItemRequest;
import com.learn.inventory.model.ReserveRequest;
import org.springframework.stereotype.Component;

@Component
public class InventoryCommandMapper {

    public ReserveRequest toReserveRequest(ReserveInventory command) {
        var items = command.getData().getItems().stream()
                .map(i -> new ReservationItemRequest(i.getProductId(), i.getQuantity()))
                .toList();
        return new ReserveRequest(command.getOrderId(), items);
    }
}
