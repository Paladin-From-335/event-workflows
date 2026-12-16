package com.learn.order.kafka.consumer;

import com.eventworkflows.contracts.events.inventory.InventoryReservationFailed;
import com.eventworkflows.contracts.events.inventory.InventoryReserved;
import com.eventworkflows.contracts.events.payment.PaymentSucceeded;
import com.learn.order.kafka.mapper.OrderEventMapper;
import com.learn.order.kafka.producer.OrderProducer;
import com.learn.order.service.OrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.avro.specific.SpecificRecord;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@Slf4j
@RequiredArgsConstructor
public class OrderEventConsumer {

    private final OrderProducer orderProducer;
    private final OrderEventMapper eventMapper;
    private final OrderService orderService;

    @KafkaListener(topics = {"inventory.events", "payments.events"})
    public void consume(ConsumerRecord<String, SpecificRecord> record) {
        switch (record.value()) {
            case InventoryReserved e -> handleInventoryReserved(e);
            case PaymentSucceeded e -> handlePaymentSucceeded(e);
            case InventoryReservationFailed e -> handleInventoryReservationFailed(e);
            default -> log.debug("Ignoring event from topic={}", record.topic());
        }
    }

    private void handleInventoryReserved(InventoryReserved event) {
        log.info("Inventory reserved for orderId={}", event.getOrderId());
        orderProducer.publishProcessPayment(eventMapper.toProcessPayment(event.getOrderId()));
    }

    private void handlePaymentSucceeded(PaymentSucceeded event) {
        log.info("Payment succeeded for orderId={}", event.getOrderId());
        orderService.confirmOrder(event.getOrderId());
        orderProducer.publishOrderConfirmed(eventMapper.toOrderConfirmed(event.getOrderId()));
    }

    private void handleInventoryReservationFailed(InventoryReservationFailed event) {
        Long orderId = event.getOrderId();
        String reason = event.getData().getReason().toString();
        log.info("Cancelling orderId={} due to inventory reservation rejection: {}", orderId, reason);

        orderService.cancelOrder(orderId);
        orderProducer.publishOrderCancelled(eventMapper.toOrderCancelled(orderId, reason));
    }
}
