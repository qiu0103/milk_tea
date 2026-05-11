package com.milktea.service;

import com.milktea.domain.OrderItem;
import com.milktea.domain.ProductShelfStatus;
import com.milktea.repository.ProductRepository;
import com.milktea.web.error.ApiException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;

@Service
public class ProductInventoryService {

    private final ProductRepository productRepository;

    public ProductInventoryService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    /** 新建待支付订单前扣减库存；任一失败抛出 {@link ApiException} 整单不回写（依赖外层事务）。 */
    @Transactional
    public void deductForNewPendingOrder(List<OrderItem> lines) {
        Instant now = Instant.now();
        for (OrderItem line : sortByProductId(lines)) {
            int updated =
                    productRepository.decrementInventoryIfAvailable(
                            line.getProductId(), line.getQuantity(), now, ProductShelfStatus.ON_SHELF);
            if (updated != 1) {
                throw ApiException.insufficientInventory("库存不足：" + line.getProductNameSnapshot());
            }
        }
    }

    @Transactional
    public void releaseForOrderLines(List<OrderItem> lines) {
        if (lines.isEmpty()) {
            return;
        }
        Instant now = Instant.now();
        for (OrderItem line : sortByProductId(lines)) {
            productRepository.incrementInventory(line.getProductId(), line.getQuantity(), now);
        }
    }

    @Transactional
    public void alignInventoryToDailyQuotaNow() {
        productRepository.alignInventoryToDailyQuota(Instant.now());
    }

    private static List<OrderItem> sortByProductId(List<OrderItem> lines) {
        return lines.stream().sorted(Comparator.comparing(OrderItem::getProductId)).toList();
    }
}
