package com.milktea.service;

import com.milktea.domain.Branch;
import com.milktea.domain.BranchProduct;
import com.milktea.domain.BranchSellable;
import com.milktea.domain.Product;
import com.milktea.repository.BranchProductRepository;
import com.milktea.repository.BranchRepository;
import com.milktea.repository.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

/**
 * 将全局商品与各分店 SKU（库存维度）对齐：新店补行、HQ 保存主档时分发库存快照。
 */
@Service
public class BranchCatalogService {

    private final BranchRepository branchRepository;
    private final BranchProductRepository branchProductRepository;
    private final ProductRepository productRepository;

    /** 创建 BranchCatalogService 实例。 */
    public BranchCatalogService(
            BranchRepository branchRepository,
            BranchProductRepository branchProductRepository,
            ProductRepository productRepository
    ) {
        this.branchRepository = branchRepository;
        this.branchProductRepository = branchProductRepository;
        this.productRepository = productRepository;
    }

    /** 确保商品rowsevery门店。 */
    @Transactional
    public void ensureProductRowsForEveryBranch(Product p) {
        List<Branch> branches = branchRepository.findByDeletedFalseOrderBySortOrderAscIdAsc();
        Instant now = Instant.now();
        for (Branch b : branches) {
            branchProductRepository
                    .findByBranch_IdAndProduct_Id(b.getId(), p.getId())
                    .orElseGet(
                            () -> {
                                /** 处理门店目录的 BranchProduct 逻辑。 */
                                BranchProduct row = new BranchProduct();
                                row.setBranch(b);
                                row.setProduct(p);
                                row.setInventory(p.getInventory());
                                row.setDailyInventory(p.getDailyInventory());
                                row.setSellableStatus(BranchSellable.ONLINE);
                                row.setCreatedAt(now);
                                row.setUpdatedAt(now);
                                return branchProductRepository.save(row);
                            });
        }
    }

    /** 同步master库存商品existingrows。 */
    @Transactional
    public void syncMasterInventoryFromProductToExistingRows(Product p) {
        List<BranchProduct> rows =
                branchProductRepository.findByProduct_Id(p.getId());
        Instant now = Instant.now();
        for (BranchProduct row : rows) {
            row.setInventory(p.getInventory());
            row.setDailyInventory(p.getDailyInventory());
            row.setUpdatedAt(now);
        }
    }

    /** 处理门店目录的 seedProductsForNewBranch 逻辑。 */
    @Transactional
    public void seedProductsForNewBranch(Branch branch) {
        Instant now = Instant.now();
        for (Product product : productRepository.findAll()) {
            if (product.isDeleted()) {
                continue;
            }
            if (branchProductRepository.findByBranch_IdAndProduct_Id(branch.getId(), product.getId()).isPresent()) {
                continue;
            }
            /** 处理门店目录的 BranchProduct 逻辑。 */
            BranchProduct row = new BranchProduct();
            row.setBranch(branch);
            row.setProduct(product);
            row.setInventory(product.getInventory());
            row.setDailyInventory(product.getDailyInventory());
            row.setSellableStatus(BranchSellable.ONLINE);
            row.setCreatedAt(now);
            row.setUpdatedAt(now);
            branchProductRepository.save(row);
        }
    }
}
