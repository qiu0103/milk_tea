package com.milktea.service.pickup;

import com.milktea.domain.Product;
import com.milktea.repository.ProductRepository;
import com.milktea.web.error.ApiException;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 无 Redis 时直接读 MySQL {@code products.prep_seconds}。 */
@Component
@ConditionalOnMissingBean(StringRedisTemplate.class)
public class MysqlProductPrepStore implements ProductPrepStore {

    private static final int DEFAULT_PREP_SECONDS = 180;

    private final ProductRepository productRepository;

    public MysqlProductPrepStore(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    /** 直接从 MySQL 读取，默认 180 秒。 */
    @Override
    public int getPrepSeconds(long productId) {
        return getPrepSecondsBatch(List.of(productId)).getOrDefault(productId, DEFAULT_PREP_SECONDS);
    }

    /** 批量从 MySQL 读取。 */
    @Override
    public Map<Long, Integer> getPrepSecondsBatch(Collection<Long> productIds) {
        Map<Long, Integer> result = new HashMap<>();
        if (productIds == null || productIds.isEmpty()) {
            return result;
        }
        List<Long> ids = productIds.stream().distinct().toList();
        for (Product p : productRepository.findAllById(ids)) {
            result.put(p.getId(), p.getPrepSeconds() > 0 ? p.getPrepSeconds() : DEFAULT_PREP_SECONDS);
        }
        for (Long id : ids) {
            result.putIfAbsent(id, DEFAULT_PREP_SECONDS);
        }
        return result;
    }

    /** 无 Redis 时仅校验范围，不写缓存。 */
    @Override
    public void putPrepSeconds(long productId, int seconds) {
        validate(seconds);
    }

    /** 无 Redis 缓存可清除。 */
    @Override
    public void removePrepSeconds(long productId) {
        // no-op
    }

    /** 校验制作时长须在 1～3600 秒之间。 */
    public static void validate(int seconds) {
        if (seconds < 1 || seconds > 3600) {
            throw ApiException.badRequest("制作时长须在 1～3600 秒之间");
        }
    }
}
