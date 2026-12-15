package com.learn.order.controller;

import com.learn.order.config.KafkaTestConfiguration;
import com.learn.order.config.PostgresTestConfiguration;
import com.learn.order.model.CreateOrderRequest;
import com.learn.order.model.Order;
import com.learn.order.model.OrderItemRequest;
import com.learn.order.repo.OrderRepo;
import com.learn.order.service.OrderService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import({PostgresTestConfiguration.class, KafkaTestConfiguration.class})
public class OrderControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private OrderService orderService;

    @Autowired
    private OrderRepo orderRepo;

    @AfterEach
    void cleanUp() {
        orderRepo.deleteAll();
    }

    @Test
    void createOrder() throws Exception {
        String request = """
                {
                  "items": [
                      {"productId": 1, "quantity": 2},
                      {"productId": 2, "quantity": 3}
                  ]
                }
                """;

        mockMvc.perform(post("/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.createdAt").isNotEmpty())
                .andExpect(jsonPath("$.items.length()").value(2));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{\"items\": []}",
            "{\"items\": [{\"productId\": 1, \"quantity\": 0}]}",
            "{\"items\": [{\"productId\": 1, \"quantity\": -1}]}",
            "{\"items\": [{\"quantity\": 2}]} ", " {\"items\":"})
    void createOrder_invalidRequestData(String request) throws Exception {
        mockMvc.perform(post("/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isBadRequest());

        assertThat(orderRepo.count()).isZero();
    }

    @Test
    void getOrder() throws Exception {
        var request = new CreateOrderRequest(List.of(new OrderItemRequest(1L, 2)));
        Order order = orderService.createOrder(request);

        mockMvc.perform(get("/orders/{id}", order.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(order.getId()))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.items[0].productId").value(1))
                .andExpect(jsonPath("$.items[0].quantity").value(2));
    }
}
