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

    /** 查找门店ID商品ID。 */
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
    /** 处理 decrementInventoryIfAvailable 逻辑。 */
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
    /** 处理 incrementInventory 逻辑。 */
    int incrementInventory(
            /** 处理 alignInventoryToDailyQuota 逻辑。 */
            @Param("branchId") Long branchId,
            @Param("productId") Long productId,
            @Param("qty") int qty,
            @Param("now") Instant now);

    @Modifying(clearAutomatically = true)
    @Query("UPDATE BranchProduct bp SET bp.inventory = bp.dailyInventory, bp.updatedAt = :now WHERE bp.branch.deleted = false")
    int alignInventoryToDailyQuota(@Param("now") Instant now);

    /** 查找门店ID可售状态商品删除状态false商品上下架状态订单商品IDdesc。 */
    Page<BranchProduct> findByBranch_IdAndSellableStatusAndProduct_DeletedFalseAndProduct_ShelfStatusOrderByProduct_IdDesc(
            Long branchId,
            BranchSellable sellable,
            ProductShelfStatus productShelfStatus,
            Pageable pageable);

    /** 查找门店ID。 */
    List<BranchProduct> findByBranch_Id(Long branchId);

    /** 查找门店ID。 */
    Page<BranchProduct> findByBranch_Id(Long branchId, Pageable pageable);

    /** 查找ID门店ID。 */
    Optional<BranchProduct> findByIdAndBranch_Id(Long id, Long branchId);

    /** 查找商品ID。 */
    List<BranchProduct> findByProduct_Id(Long productId);
}
