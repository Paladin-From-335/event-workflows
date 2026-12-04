package com.learn.inventory.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Entity
@Builder
@Table(name = "stock")
@NoArgsConstructor
@AllArgsConstructor
public class Stock {

    @Id
    private Long productId;
    private String name;
    private Integer availableQuantity;
}
