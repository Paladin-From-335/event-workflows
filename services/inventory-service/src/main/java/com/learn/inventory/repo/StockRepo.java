package com.learn.inventory.repo;

import com.learn.inventory.model.Stock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

@Repository
public interface StockRepo extends JpaRepository<Stock, Long> {

    @Modifying
    @Query("""
            UPDATE Stock s SET s.availableQuantity = s.availableQuantity - :quantity
            WHERE s.productId =:productId AND s.availableQuantity >= :quantity
            """)
    int reserve(Long productId, Integer quantity);


    @Modifying
    @Query("UPDATE Stock s SET s.availableQuantity = s.availableQuantity + :quantity WHERE s.productId =:productId")
    int release(Long productId, Integer quantity);
}
