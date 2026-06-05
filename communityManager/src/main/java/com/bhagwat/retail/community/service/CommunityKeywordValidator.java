package com.bhagwat.retail.community.service;

import com.bhagwat.retail.community.entity.CommunityNeedsAttention;
import com.bhagwat.retail.community.repository.CommunityNeedsAttentionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.*;

/**
 * Validates community keywords against interest category using AI service.
 * Runs async after community creation — does NOT block the creation flow.
 * Flags mismatches in community_needs_attention table for admin review.
 */
@Service @Slf4j @RequiredArgsConstructor
public class CommunityKeywordValidator {

    private final CommunityNeedsAttentionRepository attentionRepo;

    @Value("${ai-service.url:http://localhost:8099}")
    private String aiServiceUrl;

    @Async
    public void validateAsync(String communityId, String communityName,
                              String interestCategory, Set<String> keywords) {
        if (keywords == null || keywords.isEmpty()) return;

        try {
            Map<String, Object> request = Map.of(
                    "community_name", communityName,
                    "interest_category", interestCategory != null ? interestCategory : "DEFAULT",
                    "keywords", new ArrayList<>(keywords));

            RestTemplate rest = new RestTemplate();
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);

            @SuppressWarnings("unchecked")
            ResponseEntity<Map> resp = rest.postForEntity(
                    aiServiceUrl + "/api/ai/community/validate",
                    new HttpEntity<>(request, headers), Map.class);

            if (resp.getBody() == null) return;
            Map<String, Object> result = resp.getBody();

            boolean isValid = Boolean.TRUE.equals(result.get("is_valid"));
            if (isValid) {
                log.debug("Community {} keywords validated OK (confidence={})", communityId, result.get("confidence"));
                return;
            }

            // Flag for attention
            List<String> mismatched = (List<String>) result.getOrDefault("mismatched_keywords", List.of());
            List<String> suggested = (List<String>) result.getOrDefault("suggested_keywords", List.of());

            CommunityNeedsAttention flag = CommunityNeedsAttention.builder()
                    .communityId(communityId)
                    .communityName(communityName)
                    .interestCategory(interestCategory)
                    .keywords(String.join(", ", keywords))
                    .mismatchedKeywords(String.join(", ", mismatched))
                    .suggestedKeywords(String.join(", ", suggested))
                    .confidence((Double) result.get("confidence"))
                    .reason((String) result.get("reason"))
                    .build();
            attentionRepo.save(flag);

            log.warn("Community {} flagged: keywords don't match category '{}'. Confidence={}",
                    communityId, interestCategory, result.get("confidence"));
        } catch (Exception e) {
            log.debug("AI validation skipped for community {}: {}", communityId, e.getMessage());
        }
    }
}
