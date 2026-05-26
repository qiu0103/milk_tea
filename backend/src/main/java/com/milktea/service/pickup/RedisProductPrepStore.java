package com.milktea.service.pickup;

import com.milktea.config.PickupQueueProperties;
import com.milktea.repository.ProductRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

/** Redis Hash 缓存 {@code products.prep_seconds}，miss 时回填。 */
@Component
@ConditionalOnBean(StringRedisTemplate.class)
public class RedisProductPrepStore implements ProductPrepStore {

    private static final Logger log = LoggerFactory.getLogger(RedisProductPrepStore.class);
    private static final int DEFAULT_PREP_SECONDS = 180;

    private final PickupQueueProperties properties;
    private final StringRedisTemplate redis;
    private final ProductRepository productRepository;

    public RedisProductPrepStore(
            PickupQueueProperties properties,
            StringRedisTemplate redis,
            ProductRepository productRepository
    ) {
        this.properties = properties;
        this.redis = redis;
        this.productRepository = productRepository;
    }

    /** 先读 Redis Hash，未命中则从 MySQL 加载并回填缓存。 */
    @Override
    public int getPrepSeconds(long productId) {
        String field = Long.toString(productId);
        Object raw = redis.opsForHash().get(properties.getProductPrepKey(), field);
        String cached = raw instanceof String s ? s : null;
        if (cached != null && !cached.isBlank()) {
            return parseOrDefault(cached);
        }
        int fromDb = productRepository.findById(productId)
                .map(p -> p.getPrepSeconds() > 0 ? p.getPrepSeconds() : DEFAULT_PREP_SECONDS)
                .orElse(DEFAULT_PREP_SECONDS);
        try {
            redis.opsForHash().put(properties.getProductPrepKey(), field, Integer.toString(fromDb));
        } catch (Exception ex) {
            log.warn("Redis product prep cache fill failed for {}: {}", productId, ex.getMessage());
        }
        return fromDb;
    }

    /** 写入 Redis Hash（商品保存时与 MySQL 双写）。 */
    @Override
    public void putPrepSeconds(long productId, int seconds) {
        MysqlProductPrepStore.validate(seconds);
        redis.opsForHash().put(properties.getProductPrepKey(), Long.toString(productId), Integer.toString(seconds));
    }

    /** 商品软删时从 Hash 移除该字段。 */
    @Override
    public void removePrepSeconds(long productId) {
        redis.opsForHash().delete(properties.getProductPrepKey(), Long.toString(productId));
    }

    private static int parseOrDefault(String raw) {
        try {
            int v = Integer.parseInt(raw.trim());
            return v > 0 ? v : DEFAULT_PREP_SECONDS;
        } catch (NumberFormatException e) {
            return DEFAULT_PREP_SECONDS;
        }
    }
}
