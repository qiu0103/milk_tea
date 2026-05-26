package com.milktea.service.pickup;

import com.milktea.repository.ProductRepository;
import com.milktea.web.error.ApiException;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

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
        return productRepository.findById(productId)
                .map(p -> p.getPrepSeconds() > 0 ? p.getPrepSeconds() : DEFAULT_PREP_SECONDS)
                .orElse(DEFAULT_PREP_SECONDS);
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
