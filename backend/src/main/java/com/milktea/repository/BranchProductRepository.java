package com.milktea.repository;

import com.milktea.domain.BranchProduct;
import com.milktea.domain.BranchSellable;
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

public interface BranchProductRepository extends JpaRepository<BranchProduct, Long> {

    Optional<BranchProduct> findByBranch_IdAndProduct_Id(Long branchId, Long productId);

    @Modifying(clearAutomatically = true)
    @Query(
            """
            UPDATE BranchProduct bp SET bp.inventory = bp.inventory - :qty, bp.updatedAt = :now
            WHERE bp.branch.id = :branchId AND bp.product.id = :productId
            AND bp.inventory >= :qty AND bp.sellableStatus = :branchOnline
            AND bp.product.deleted = false AND bp.product.shelfStatus = :productOnShelf
            """
    )
    int decrementInventoryIfAvailable(
            @Param("branchId") Long branchId,
            @Param("productId") Long productId,
            @Param("qty") int qty,
            @Param("now") Instant now,
            @Param("branchOnline") BranchSellable branchOnline,
            @Param("productOnShelf") ProductShelfStatus productOnShelf
    );

    @Modifying(clearAutomatically = true)
    @Query(
            """
            UPDATE BranchProduct bp SET bp.inventory = bp.inventory + :qty, bp.updatedAt = :now
            WHERE bp.branch.id = :branchId AND bp.product.id = :productId AND bp.product.deleted = false
            """
    )
    int incrementInventory(
            @Param("branchId") Long branchId,
            @Param("productId") Long productId,
            @Param("qty") int qty,
            @Param("now") Instant now);

    @Modifying(clearAutomatically = true)
    @Query("UPDATE BranchProduct bp SET bp.inventory = bp.dailyInventory, bp.updatedAt = :now WHERE bp.branch.deleted = false")
    int alignInventoryToDailyQuota(@Param("now") Instant now);

    Page<BranchProduct> findByBranch_IdAndSellableStatusAndProduct_DeletedFalseAndProduct_ShelfStatusOrderByProduct_IdDesc(
            Long branchId,
            BranchSellable sellable,
            ProductShelfStatus productShelfStatus,
            Pageable pageable);

    List<BranchProduct> findByBranch_Id(Long branchId);

    Page<BranchProduct> findByBranch_Id(Long branchId, Pageable pageable);

    Optional<BranchProduct> findByIdAndBranch_Id(Long id, Long branchId);

    List<BranchProduct> findByProduct_Id(Long productId);

    /**
     * 智能点单：加载分店可售且有库存的商品，并预取标签（规格组由 @BatchSize 加载）。
     */
    @Query(
            """
            SELECT DISTINCT bp FROM BranchProduct bp
            JOIN FETCH bp.product p
            LEFT JOIN FETCH p.tags
            WHERE bp.branch.id = :branchId
            AND bp.sellableStatus = :sellable
            AND p.deleted = false
            AND p.shelfStatus = :shelf
            AND bp.inventory > 0
            ORDER BY p.id DESC
            """
    )
    List<BranchProduct> findSellableInStockCatalogForBranch(
            @Param("branchId") Long branchId,
            @Param("sellable") BranchSellable sellable,
            @Param("shelf") ProductShelfStatus shelf);
}
