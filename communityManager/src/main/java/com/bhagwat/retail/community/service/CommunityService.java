package com.bhagwat.retail.community.service;

import com.bhagwat.retail.community.dto.CommunityResponseDto;
import com.bhagwat.retail.community.dto.CreateCommunityRequestDto;
import com.bhagwat.retail.community.entity.Community;
import com.bhagwat.retail.community.entity.CommunityDocument;
import com.bhagwat.retail.community.entity.CommunityMemberDocument;
import com.bhagwat.retail.community.entity.CustomerCommunityMapping;
import com.bhagwat.retail.community.mapper.CommunityMapper;
import com.bhagwat.retail.community.repository.CommunityMemberSearchRepository;
import com.bhagwat.retail.community.repository.CommunityRepository;
import com.bhagwat.retail.community.repository.CommunitySearchRepository;
import com.bhagwat.retail.community.repository.CustomerCommunityMappingRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

@Service
@RequiredArgsConstructor
public class CommunityService {
    private final CommunitySearchRepository communitySearchRepository;
    private final CommunityRepository communityRepository;
    private final CustomerCommunityMappingRepository customerCommunityMappingRepository;
    private final CommunityMemberSearchRepository communityMemberSearchRepository;
    private final SearchKeyWordService searchKeyService;
    private final CommunityKeywordValidator keywordValidator;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final com.fasterxml.jackson.databind.ObjectMapper objectMapper;
    private final ProductCommunityAffinityEngine affinityEngine;
    private final MembershipEvents membershipEvents;
    private final MemberCodes memberCodes;

    @Transactional
    public CommunityResponseDto createCommunity(CreateCommunityRequestDto request) {

        Set<String> hashKeys = request.getKeywords();
        if (hashKeys.size() > 7) {
            throw new IllegalArgumentException("More then 7 hash keys are not required.");
        }

        // Validate no existing community shares all these keywords
        List<Community> matchingCommunities = communityRepository.findByKeywordsContainingAll(hashKeys, hashKeys.size());

        if (!matchingCommunities.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Community already exists with these hash keys: " + matchingCommunities.get(0).getCommunityName());
        }

        CompletableFuture.runAsync(() -> searchKeyService.createSearchKey(new ArrayList<>(request.getKeywords())));

        // Save to PostgreSQL
        Community community = new Community();
        community.setCommunityName(request.getCommunityName());
        community.setCommunityUid(request.getCommunityUid());
        community.setCommunityType(request.getType());
        community.setInterestCategory(request.getInterestCategory());
        community.setLocation(request.getLocation());
        community.setKeywords(request.getKeywords());
        community.setCreatedBy(request.getCustomerId() != null ? request.getCustomerId().toString() : null);
        community.setCreatedDate(LocalDateTime.now());
        community.setUpdatedDate(LocalDateTime.now());
        Community savedCom = communityRepository.save(community);

        // Save to Elasticsearch communities index
        CommunityDocument communityDocument = new CommunityDocument();
        communityDocument.setCommunityName(request.getCommunityName());
        communityDocument.setCommunityUid(request.getCommunityUid());
        communityDocument.setType(request.getType());
        communityDocument.setInterestCategory(request.getInterestCategory());
        communityDocument.setLocation(request.getLocation());
        communityDocument.setKeywords(request.getKeywords());
        communityDocument.setCreatedDate(Instant.now());
        communityDocument.setUpdatedDate(Instant.now());
        CommunityDocument savedDocument = communitySearchRepository.save(communityDocument);

        // Create moderator mapping in PostgreSQL
        CustomerCommunityMapping moderatorMapping = new CustomerCommunityMapping();
        moderatorMapping.setCommunity(savedCom);
        moderatorMapping.setCustomerId(request.getCustomerId());
        moderatorMapping.setRole(CustomerCommunityMapping.Role.MODERATOR);
        moderatorMapping.setJoinedDate(Instant.now());
        String creatorCode = memberCodes.ensureOn(moderatorMapping);
        customerCommunityMappingRepository.save(moderatorMapping);
        membershipEvents.joined(savedCom, request.getCustomerId(), CustomerCommunityMapping.Role.MODERATOR, creatorCode);

        // Mirror to Elasticsearch community_members index
        CommunityMemberDocument memberDoc = CommunityMemberDocument.builder()
                .communityId(String.valueOf(savedCom.getId()))
                .communityUid(request.getCommunityUid())
                .communityName(savedCom.getCommunityName())
                .customerId(request.getCustomerId().toString())
                .isModerator(true)
                .joinedDate(Instant.now())
                .build();
        communityMemberSearchRepository.save(memberDoc);

        // Async AI validation — flags if keywords don't match interest category
        keywordValidator.validateAsync(
                String.valueOf(savedCom.getId()), savedCom.getCommunityName(),
                request.getInterestCategory() != null ? request.getInterestCategory().name() : null,
                request.getKeywords());

        // Publish community.created event for feedService
        try {
            String event = objectMapper.writeValueAsString(Map.of(
                    "communityId", String.valueOf(savedCom.getId()),
                    "communityName", savedCom.getCommunityName()));
            kafkaTemplate.send("community.created", String.valueOf(savedCom.getId()), event);
        } catch (Exception ignored) {}

        // Async: compute reverse affinity — link existing products to this new community
        final String comId = String.valueOf(savedCom.getId());
        final String comName = savedCom.getCommunityName();
        final Set<String> comKeywords = savedCom.getKeywords();
        CompletableFuture.runAsync(() -> affinityEngine.recomputeForCommunity(comId, comName, comKeywords));

        return CommunityMapper.toCommunityResponseDto(savedDocument);
    }
}
