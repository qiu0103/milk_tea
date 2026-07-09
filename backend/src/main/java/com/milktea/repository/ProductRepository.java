package com.milktea.repository;

import com.milktea.domain.Product;
import com.milktea.domain.ProductShelfStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Long> {

    List<Product> findByIdInAndDeletedFalseAndShelfStatus(Collection<Long> ids, ProductShelfStatus status);

    Page<Product> findByDeletedFalseAndShelfStatus(ProductShelfStatus status, Pageable pageable);

    Optional<Product> findByIdAndDeletedFalseAndShelfStatus(Long id, ProductShelfStatus status);

    Page<Product> findByDeletedFalse(Pageable pageable);

    Optional<Product> findByIdAndDeletedFalse(Long id);

    Optional<Product> findFirstByNameAndDeletedFalse(String name);

    List<Product> findByDeletedFalse();

    List<Product> findByPriceAndPrepSecondsAndDeletedFalse(BigDecimal price, int prepSeconds);
    @Query(
            """
            UPDATE Product p SET p.inventory = p.inventory - :qty, p.updatedAt = :now
            WHERE p.id = :id AND p.deleted = false AND p.inventory >= :qty
            AND p.shelfStatus = :onShelf
            """
    )
    int decrementInventoryIfAvailable(
            @Param("id") Long id,
            @Param("qty") int qty,
            @Param("now") Instant now,
            @Param("onShelf") ProductShelfStatus onShelf
    );

    @Modifying(clearAutomatically = true)
    @Query(
            """
            UPDATE Product p SET p.inventory = p.inventory + :qty, p.updatedAt = :now
            WHERE p.id = :id AND p.deleted = false
            """
    )
    int incrementInventory(@Param("id") Long id, @Param("qty") int qty, @Param("now") Instant now);

    @Modifying(clearAutomatically = true)
    @Query("UPDATE Product p SET p.inventory = p.dailyInventory, p.updatedAt = :now WHERE p.deleted = false")
    int alignInventoryToDailyQuota(@Param("now") Instant now);
}
