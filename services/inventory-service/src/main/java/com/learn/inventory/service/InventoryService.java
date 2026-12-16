package com.learn.inventory.service;

import com.learn.inventory.exception.InsufficientStockException;
import com.learn.inventory.model.*;
import com.learn.inventory.repo.ReservationRepo;
import com.learn.inventory.repo.StockRepo;
import jakarta.persistence.EntityNotFoundException;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Comparator;

@Service
@RequiredArgsConstructor
public class InventoryService {

    private final StockRepo stockRepo;
    private final ReservationRepo reservationRepo;

    @Transactional
    public void reserve(ReserveRequest request) {
        if (reservationRepo.findByOrderId(request.orderId()).isPresent()) {
            return;
        }
        Reservation reservation = Reservation.builder().orderId(request.orderId()).build();

        //same locking order reduces risks of deadlocks
        var items = request.items().stream().sorted(Comparator.comparing(ReservationItemRequest::productId)).toList();
        for (var item : items) {
            int updated = stockRepo.reserve(item.productId(), item.quantity());
            if (updated == 0) throw new InsufficientStockException(item.productId(), item.quantity());
            ReservationItem reservationItem = ReservationItem.builder()
                    .stock(stockRepo.getReferenceById(item.productId()))
                    .quantity(item.quantity()).build();
            reservation.addItem(reservationItem);
        }
        reservationRepo.save(reservation);
    }

    @Transactional
    public void release(Long orderId) {
        Reservation reservation = reservationRepo.findByOrderIdForUpdate(orderId)
                .orElseThrow(() -> new EntityNotFoundException("Reservation not found for order: " + orderId));
        if (reservation.getStatus() == Reservation.Status.RELEASED) return;

        //consistent locking order reduces risks of deadlocks
        var items = reservation.getItems().stream()
                .sorted(Comparator.comparing(item -> item.getStock().getProductId()))
                .toList();
        for (var item : items) {
            stockRepo.release(item.getStock().getProductId(), item.getQuantity());
        }
        reservation.setStatus(Reservation.Status.RELEASED);
    }
}
