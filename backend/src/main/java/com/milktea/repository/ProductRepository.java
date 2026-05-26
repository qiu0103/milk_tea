package com.milktea.repository;

import com.milktea.domain.Product;
import com.milktea.domain.ProductShelfStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Long> {

    /** 查找IDin删除状态false上下架状态。 */
    List<Product> findByIdInAndDeletedFalseAndShelfStatus(Collection<Long> ids, ProductShelfStatus status);

    /** 查找删除状态false上下架状态。 */
    Page<Product> findByDeletedFalseAndShelfStatus(ProductShelfStatus status, Pageable pageable);

    /** 查找ID删除状态false上下架状态。 */
    Optional<Product> findByIdAndDeletedFalseAndShelfStatus(Long id, ProductShelfStatus status);

    /** 查找删除状态false。 */
    Page<Product> findByDeletedFalse(Pageable pageable);

    /** 查找ID删除状态false。 */
    Optional<Product> findByIdAndDeletedFalse(Long id);

    @Modifying(clearAutomatically = true)
    @Query(
            """
            UPDATE Product p SET p.inventory = p.inventory - :qty, p.updatedAt = :now
            WHERE p.id = :id AND p.deleted = false AND p.inventory >= :qty
            AND p.shelfStatus = :onShelf
            """
    )
    /** 处理 decrementInventoryIfAvailable 逻辑。 */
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
    /** 处理 incrementInventory 逻辑。 */
    int incrementInventory(@Param("id") Long id, @Param("qty") int qty, @Param("now") Instant now);

    /** 处理 alignInventoryToDailyQuota 逻辑。 */
    @Modifying(clearAutomatically = true)
    @Query("UPDATE Product p SET p.inventory = p.dailyInventory, p.updatedAt = :now WHERE p.deleted = false")
    int alignInventoryToDailyQuota(@Param("now") Instant now);
}
