package com.milktea.service;

import com.milktea.domain.BranchSellable;
import com.milktea.domain.OrderItem;
import com.milktea.domain.ProductShelfStatus;
import com.milktea.repository.BranchProductRepository;
import com.milktea.web.error.ApiException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;

@Service
public class ProductInventoryService {

    private final BranchProductRepository branchProductRepository;

    /** 创建 ProductInventoryService 实例。 */
    public ProductInventoryService(BranchProductRepository branchProductRepository) {
        this.branchProductRepository = branchProductRepository;
    }

    /** 新建待支付订单前扣减库存；任一失败抛出 {@link ApiException} 整单不回写（依赖外层事务）。 */
    @Transactional
    public void deductForNewPendingOrder(Long branchId, List<OrderItem> lines) {
        Instant now = Instant.now();
        for (OrderItem line : sortByProductId(lines)) {
            int updated =
                    branchProductRepository.decrementInventoryIfAvailable(
                            branchId,
                            line.getProductId(),
                            line.getQuantity(),
                            now,
                            BranchSellable.ONLINE,
                            ProductShelfStatus.ON_SHELF);
            if (updated != 1) {
                throw ApiException.insufficientInventory("库存不足：" + line.getProductNameSnapshot());
            }
        }
    }

    /** 处理商品库存的 releaseForOrderLines 逻辑。 */
    @Transactional
    public void releaseForOrderLines(Long branchId, List<OrderItem> lines) {
        if (lines.isEmpty()) {
            return;
        }
        Instant now = Instant.now();
        for (OrderItem line : sortByProductId(lines)) {
            branchProductRepository.incrementInventory(branchId, line.getProductId(), line.getQuantity(), now);
        }
    }

    /** 处理商品库存的 alignInventoryToDailyQuotaNow 逻辑。 */
    @Transactional
    public void alignInventoryToDailyQuotaNow() {
        branchProductRepository.alignInventoryToDailyQuota(Instant.now());
    }

    /** 处理商品库存的 sortByProductId 逻辑。 */
    private static List<OrderItem> sortByProductId(List<OrderItem> lines) {
        return lines.stream().sorted(Comparator.comparing(OrderItem::getProductId)).toList();
    }
}
