package com.bhagwat.retail.community.service;

import com.bhagwat.retail.community.entity.SearchKeyWords;
import com.bhagwat.retail.community.repository.SearchKeyWordsRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.connection.Limit;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.data.redis.connection.RedisZSetCommands.Range;


import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SearchKeyWordService {
    private static final String REDIS_SEARCH_KEY_PREFIX = "search:autocomplete:";
    private final SearchKeyWordsRepository searchKeyRepository;
    private final RedisTemplate<String, String> redisTemplate;


    /**
     * Creates a new search key if it doesn't already exist.
     * Throws an exception if the key is a duplicate.
     * After saving to the database, it is also added to Redis for fast lookups.
     *
     * @param key The 17-character key to create.
     * @return The created SearchKey entity.
     * @throws RuntimeException if the key already exists.
     */
    public List<SearchKeyWords> createSearchKey(List<String> keys) {
        // First, check the database to ensure the key is unique.
        keys.stream()
                .filter(key -> key.length() > 17 || key.length() < 3)
                .findFirst()
                .ifPresent(invalidKey -> {
                    throw new IllegalArgumentException("Invalid key '" + invalidKey + "': Search keys must be between 3 and 17 characters long.");
                });
        List<SearchKeyWords> savedKeys = new ArrayList<>();
        for (String key : keys) {
            // Check the database to ensure the key is unique.
            Optional<SearchKeyWords> existingKey = searchKeyRepository.findBySearchKey(key);
            if (existingKey.isPresent()) {
                System.err.println("Search key '" + key + "' already exists. Skipping.");
                continue; // Skip to the next key in the list.
            }

            // Save the key to the database (source of truth).
            SearchKeyWords newKey = new SearchKeyWords(key);
            searchKeyRepository.save(newKey);

            // Add the key to Redis for fast prefix matching.
            // We use a Redis Sorted Set for efficient, ordered storage.
            String redisKey = REDIS_SEARCH_KEY_PREFIX + key.substring(0, 1);
            redisTemplate.opsForZSet().add(redisKey, key, 0); // Score doesn't matter for this use case

            savedKeys.add(newKey);
        }
        return savedKeys;
    }
    /**
     * Performs an autocomplete search based on the provided input string.
     * It first finds keys starting with the input from Redis, then finds
     * keys containing the input from the database.
     *
     * @param input The search string (must be at least 3 characters).
     * @return A list of matching search keys.
     */
    public List<String> autocompleteSearch(String input) {
        if (input == null || input.length() < 3) {
            return Collections.emptyList();
        }

        String inputLower = input.toLowerCase();

        // 1. Get keys that START WITH the input from Redis (primary and fastest search)
        Set<String> startsWithResults = new java.util.LinkedHashSet<>();
        // The sorted set key is based on the first character for better organization
        String redisKey = REDIS_SEARCH_KEY_PREFIX + inputLower.substring(0, 1);

        Range range = new Range();
        range.gte(inputLower);
        range.lt(inputLower + "\uffff");

        Set<String> redisMatches = redisTemplate.opsForZSet().rangeByLex(redisKey, range, Limit.unlimited());

        if (redisMatches != null) {
            startsWithResults.addAll(redisMatches.stream()
                    .filter(s -> s.toLowerCase().startsWith(inputLower))
                    .collect(Collectors.toSet()));
        }

        // 2. Get keys that CONTAIN the input from the database (secondary search)
        // This is a reliable fallback and more memory-efficient than Redis for contains.
        List<SearchKeyWords> containsResults = searchKeyRepository.findBySearchKeyContaining(input);

        List<String> combinedResults = new ArrayList<>(startsWithResults);

        // Add contains results, avoiding duplicates from the startsWith set.
        for (SearchKeyWords key : containsResults) {
            if (!combinedResults.contains(key.getSearchKey())) {
                combinedResults.add(key.getSearchKey());
            }
        }

        return combinedResults;
    }
}
