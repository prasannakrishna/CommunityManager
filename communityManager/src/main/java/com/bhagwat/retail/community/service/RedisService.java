package com.bhagwat.retail.community.service;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class RedisService {
    private static final String REDIS_KEY_PREFIX = "community:";
    private static final int TOP_PRODUCTS_LIMIT = 50;

    private final RedisTemplate<String, Object> redisTemplate;
    private final ZSetOperations<String, Object> zSetOperations;

    public boolean createOrUpdateCommunityProductWeight(String communityId, String productId, double weight) {
        String key = "community:" + communityId;
        return zSetOperations.add(key, productId, weight);
    }

    @Autowired
    public RedisService(RedisTemplate<String, Object> redisTemplate) {
        this.redisTemplate = redisTemplate;
        this.zSetOperations = redisTemplate.opsForZSet();
    }
    /**
     * Retrieves the top products for a given community from the Redis Sorted Set.
     * The `ZREVRANGE` command is used to get members in descending order of their scores.
     *
     * @param communityId The ID of the community.
     * @return A list of the top 50 product IDs.
     */
    public List<String> getTopProducts(String communityId) {
        String key = "community:" + communityId;
        Set<Object> topProducts = zSetOperations.reverseRange(key, 0, 49);
        if (topProducts != null) {
            return topProducts.stream()
                    .map(Object::toString)
                    .collect(Collectors.toList());
        }
        return List.of();
    }
}
