package com.milktea.service.pickup;

import com.milktea.config.PickupQueueProperties;
import com.milktea.domain.Product;
import com.milktea.repository.ProductRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Redis Hash 缓存 {@code products.prep_seconds}，miss 时回填。 */
@Component
@ConditionalOnProperty(prefix = "milktea.report.redis", name = "enabled", havingValue = "true")
public class RedisProductPrepStore implements ProductPrepStore {

    private static final Logger log = LoggerFactory.getLogger(RedisProductPrepStore.class);
    static final int DEFAULT_PREP_SECONDS = 180;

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
        return getPrepSecondsBatch(List.of(productId)).getOrDefault(productId, DEFAULT_PREP_SECONDS);
    }

    /** 一次 HMGET 批量读；miss 批量查 DB 并 pipeline 回填。 */
    @Override
    public Map<Long, Integer> getPrepSecondsBatch(Collection<Long> productIds) {
        Map<Long, Integer> result = new HashMap<>();
        if (productIds == null || productIds.isEmpty()) {
            return result;
        }
        List<Long> ids = productIds.stream().distinct().toList();
        List<String> fields = ids.stream().map(String::valueOf).toList();
        List<String> cached = redis.<String, String>opsForHash().multiGet(properties.getProductPrepKey(), fields);
        List<Long> missIds = new ArrayList<>();
        for (int i = 0; i < ids.size(); i++) {
            Long id = ids.get(i);
            String value = cached != null && i < cached.size() ? cached.get(i) : null;
            if (value != null && !value.isBlank()) {
                result.put(id, parseOrDefault(value));
            } else {
                missIds.add(id);
            }
        }
        if (!missIds.isEmpty()) {
            Map<Long, Integer> fromDb = loadFromDb(missIds);
            result.putAll(fromDb);
            try {
                fromDb.forEach((id, seconds) ->
                        redis.opsForHash().put(properties.getProductPrepKey(), Long.toString(id), Integer.toString(seconds)));
            } catch (Exception ex) {
                log.warn("Redis product prep batch cache fill failed: {}", ex.getMessage());
            }
        }
        return result;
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

    private Map<Long, Integer> loadFromDb(List<Long> productIds) {
        Map<Long, Integer> map = new HashMap<>();
        for (Product p : productRepository.findAllById(productIds)) {
            map.put(p.getId(), p.getPrepSeconds() > 0 ? p.getPrepSeconds() : DEFAULT_PREP_SECONDS);
        }
        for (Long id : productIds) {
            map.putIfAbsent(id, DEFAULT_PREP_SECONDS);
        }
        return map;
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
