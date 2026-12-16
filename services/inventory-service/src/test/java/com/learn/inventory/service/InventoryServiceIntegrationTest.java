package com.learn.inventory.service;

import com.learn.inventory.config.PostgresTestConfiguration;
import com.learn.inventory.exception.InsufficientStockException;
import com.learn.inventory.model.Reservation;
import com.learn.inventory.model.ReservationItemRequest;
import com.learn.inventory.model.ReserveRequest;
import com.learn.inventory.repo.ReservationRepo;
import com.learn.inventory.repo.StockRepo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.junit.jupiter.api.Assertions.assertAll;

@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({PostgresTestConfiguration.class, InventoryService.class})
@Transactional(propagation = Propagation.NOT_SUPPORTED)
public class InventoryServiceIntegrationTest {

    @Autowired
    private InventoryService inventoryService;

    @Autowired
    private StockRepo stockRepo;

    @Autowired
    private ReservationRepo reservationRepo;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void resetDB() {
        reservationRepo.deleteAll();
        jdbcTemplate.update("""
                UPDATE stock SET available_quantity = CASE product_id
                        WHEN 1 THEN 10
                        WHEN 2 THEN 20
                        WHEN 3 THEN 5
                        WHEN 4 THEN 0
                        WHEN 5 THEN 100
                    END WHERE product_id IN (1, 2, 3, 4, 5)
                """);
    }

    @Test
    void reserve() {
        Long orderId = 1L;
        var request = new ReserveRequest(orderId, List.of(
                new ReservationItemRequest(1L, 2), new ReservationItemRequest(2L, 3)));

        inventoryService.reserve(request);
        Reservation reservation = reservationRepo.findByOrderId(orderId).orElseThrow();

        assertAll(
                () -> assertThat(reservation.getStatus()).isEqualTo(Reservation.Status.RESERVED),
                () -> assertThat(getAvailableQuantity(1L)).isEqualTo(8),
                () -> assertThat(getAvailableQuantity(2L)).isEqualTo(17),
                () -> assertThat(jdbcTemplate.queryForList(
                        "SELECT product_id, quantity FROM reservation_items WHERE reservation_id = ?",
                        reservation.getId())).containsExactlyInAnyOrder(
                        Map.of("product_id", 1L, "quantity", 2),
                        Map.of("product_id", 2L, "quantity", 3))
        );
    }

    @Test
    void reserve_insufficientStock() {
        Long orderId = 1L;
        var request = new ReserveRequest(orderId, List.of(
                new ReservationItemRequest(1L, 2), new ReservationItemRequest(2L, 35)));

        var exception = catchThrowable(() -> inventoryService.reserve(request));

        assertAll(
                () -> assertThat(exception).isInstanceOf(InsufficientStockException.class),
                () -> assertThat(getAvailableQuantity(1L)).isEqualTo(10),
                () -> assertThat(getAvailableQuantity(2L)).isEqualTo(20),
                () -> assertThat(reservationRepo.findByOrderId(orderId)).isEmpty()
        );
    }

    @Test
    void reserve_concurrentRequests() throws Exception {
        var firstRequest = new ReserveRequest(1L, List.of(new ReservationItemRequest(1L, 7)));
        var secondRequest = new ReserveRequest(2L, List.of(new ReservationItemRequest(1L, 7)));

        var readyLatch = new CountDownLatch(2);
        var startLatch = new CountDownLatch(1);

        try (var exec = Executors.newFixedThreadPool(2)) {
            var res1 = exec.submit(() -> executeReservation(readyLatch, startLatch, firstRequest));
            var res2 = exec.submit(() -> executeReservation(readyLatch, startLatch, secondRequest));

            try {
                assertThat(readyLatch.await(5, TimeUnit.SECONDS)).isTrue();
            } finally {
                startLatch.countDown();
            }
            var fail1 = res1.get(10, TimeUnit.SECONDS);
            var fail2 = res2.get(10, TimeUnit.SECONDS);

            assertAll(
                    () -> assertThat(Arrays.asList(fail1, fail2))
                            .containsExactlyInAnyOrder(null, InsufficientStockException.class),
                    () -> assertThat(getAvailableQuantity(1L)).isEqualTo(3),
                    () -> assertThat(reservationRepo.count()).isEqualTo(1)
            );

        }
    }

    @Test
    void release() {
        Long orderId = 1L;
        inventoryService.reserve(new ReserveRequest(orderId, List.of(
                new ReservationItemRequest(1L, 2), new ReservationItemRequest(2L, 3))));

        inventoryService.release(orderId);
        Reservation reservation = reservationRepo.findByOrderId(orderId).orElseThrow();

        assertAll(
                () -> assertThat(reservation.getStatus()).isEqualTo(Reservation.Status.RELEASED),
                () -> assertThat(getAvailableQuantity(1L)).isEqualTo(10),
                () -> assertThat(getAvailableQuantity(2L)).isEqualTo(20)
        );

    }

    @Test
    void release_concurrentRequests() throws Exception {
        Long orderId = 1L;
        inventoryService.reserve(new ReserveRequest(orderId, List.of(new ReservationItemRequest(1L, 7))));

        var readyLatch = new CountDownLatch(2);
        var startLatch = new CountDownLatch(1);

        try (var exec = Executors.newFixedThreadPool(2)) {
            var res1 = exec.submit(() -> executeRelease(readyLatch, startLatch, orderId));
            var res2 = exec.submit(() -> executeRelease(readyLatch, startLatch, orderId));

            try {
                assertThat(readyLatch.await(5, TimeUnit.SECONDS)).isTrue();
            } finally {
                startLatch.countDown();
            }

            res1.get(10, TimeUnit.SECONDS);
            res2.get(10, TimeUnit.SECONDS);

            Reservation reservation = reservationRepo.findByOrderId(orderId).orElseThrow();

            assertAll(
                    () -> assertThat(getAvailableQuantity(1L)).isEqualTo(10),
                    () -> assertThat(reservation.getStatus()).isEqualTo(Reservation.Status.RELEASED)
            );

        }
    }

    private int getAvailableQuantity(Long productId) {
        return stockRepo.findById(productId).orElseThrow().getAvailableQuantity();
    }

    private Class<?> executeReservation(CountDownLatch ready, CountDownLatch start,
                                        ReserveRequest request) throws InterruptedException {
        ready.countDown();
        start.await();
        var fail = catchThrowable(() -> inventoryService.reserve(request));
        return fail == null ? null : fail.getClass();
    }

    private Void executeRelease(CountDownLatch ready, CountDownLatch start,
                                Long orderId) throws InterruptedException {
        ready.countDown();
        start.await();

        inventoryService.release(orderId);
        return null;
    }
}
