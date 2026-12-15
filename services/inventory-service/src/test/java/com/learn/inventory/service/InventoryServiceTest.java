package com.learn.inventory.service;

import com.learn.inventory.model.*;
import com.learn.inventory.repo.ReservationRepo;
import com.learn.inventory.repo.StockRepo;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.groups.Tuple.tuple;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class InventoryServiceTest {

    @Mock
    private StockRepo stockRepo;

    @Mock
    private ReservationRepo reservationRepo;

    @InjectMocks
    private InventoryService inventoryService;

    @Test
    void reserve() {
        Long orderId = 1L;
        var request = new ReserveRequest(orderId, List.of(
                new ReservationItemRequest(1L, 2), new ReservationItemRequest(2L, 3)));

        Stock firstStock = Stock.builder().productId(1L).build();
        Stock secondStock = Stock.builder().productId(2L).build();

        when(reservationRepo.findByOrderId(orderId)).thenReturn(Optional.empty());
        when(stockRepo.reserve(1L, 2)).thenReturn(1);
        when(stockRepo.reserve(2L, 3)).thenReturn(1);
        when(stockRepo.getReferenceById(1L)).thenReturn(firstStock);
        when(stockRepo.getReferenceById(2L)).thenReturn(secondStock);

        inventoryService.reserve(request);

        ArgumentCaptor<Reservation> captor = ArgumentCaptor.forClass(Reservation.class);
        verify(reservationRepo).save(captor.capture());

        Reservation reservation = captor.getValue();

        assertAll(
                () -> assertThat(reservation.getOrderId()).isEqualTo(orderId),
                () -> assertThat(reservation.getStatus()).isEqualTo(Reservation.Status.RESERVED),
                () -> assertThat(reservation.getCreatedAt()).isNotNull(),
                () -> assertThat(reservation.getItems()).extracting(
                                i -> i.getStock().getProductId(),
                                ReservationItem::getQuantity, ReservationItem::getReservation)
                        .containsExactlyInAnyOrder(tuple(1L, 2, reservation), tuple(2L, 3, reservation))
        );
    }

    @Test
    void reserve_reservationExists() {
        var request = new ReserveRequest(1L, List.of(new ReservationItemRequest(1L, 2)));
        Reservation reservation = new Reservation();

        when(reservationRepo.findByOrderId(anyLong())).thenReturn(Optional.of(reservation));
        inventoryService.reserve(request);

        verifyNoMoreInteractions(reservationRepo);
        verifyNoInteractions(stockRepo);
    }

    @Test
    void reserve_stockUnavailable() {
        Long orderId = 1L;
        Long productId = 1L;
        var request = new ReserveRequest(orderId, List.of(new ReservationItemRequest(productId, 2)));

        when(reservationRepo.findByOrderId(orderId)).thenReturn(Optional.empty());
        when(stockRepo.reserve(eq(orderId), anyInt())).thenReturn(0);

        assertThatThrownBy(() -> inventoryService.reserve(request))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Insufficient stock for product: " + productId);

        verifyNoMoreInteractions(reservationRepo);
        verifyNoMoreInteractions(stockRepo);
    }

    @Test
    void release() {
        Long orderId = 1L;
        Reservation reservation = Reservation.builder().orderId(orderId).status(Reservation.Status.RESERVED).build();
        reservation.addItem(ReservationItem.builder()
                .stock(Stock.builder().productId(1L).build())
                .quantity(2)
                .build());
        reservation.addItem(ReservationItem.builder()
                .stock(Stock.builder().productId(2L).build())
                .quantity(3)
                .build());

        when(reservationRepo.findByOrderIdForUpdate(orderId)).thenReturn(Optional.of(reservation));
        inventoryService.release(orderId);

        assertThat(reservation.getStatus()).isEqualTo(Reservation.Status.RELEASED);

        verify(stockRepo).release(1L, 2);
        verify(stockRepo).release(2L, 3);
    }

    @Test
    void release_reservationDoesNotExist() {
        Long orderId = 1L;
        when(reservationRepo.findByOrderIdForUpdate(orderId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> inventoryService.release(orderId))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage("Reservation not found for order: " + orderId);

        verifyNoMoreInteractions(reservationRepo);
        verifyNoInteractions(stockRepo);
    }
}
