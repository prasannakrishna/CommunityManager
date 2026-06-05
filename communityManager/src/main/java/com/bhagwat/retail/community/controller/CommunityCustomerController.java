package com.bhagwat.retail.community.controller;

import com.bhagwat.retail.community.entity.Community;
import com.bhagwat.retail.community.entity.CommunityDocument;
import com.bhagwat.retail.community.entity.CommunityMemberDocument;
import com.bhagwat.retail.community.repository.CommunityMemberSearchRepository;
import com.bhagwat.retail.community.repository.CommunityRepository;
import com.bhagwat.retail.community.repository.CommunitySearchRepository;
import com.bhagwat.retail.community.service.CustomerCommunityService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/community-customer")
@RequiredArgsConstructor
public class CommunityCustomerController {

    private final CustomerCommunityService customerCommunityService;
    private final CommunityMemberSearchRepository communityMemberSearchRepository;
    private final CommunityRepository communityRepository;
    private final CommunitySearchRepository communitySearchRepository;

    /**
     * Resolve communityId — accepts Long ID or communityUid.
     * If community exists in ES but not PostgreSQL, syncs it from ES to PostgreSQL.
     */
    private Long resolveCommunityId(String communityIdStr) {
        // Try as Long first
        try { return Long.parseLong(communityIdStr); } catch (NumberFormatException ignored) {}
        // Try as communityUid in PostgreSQL
        var byUid = communityRepository.findByCommunityUid(communityIdStr);
        if (byUid.isPresent()) return byUid.get().getId();
        // Not in PostgreSQL — look up in Elasticsearch and sync
        log.info("Community uid={} not in PostgreSQL, syncing from Elasticsearch", communityIdStr);
        Iterable<CommunityDocument> allDocs = communitySearchRepository.findAll();
        CommunityDocument esDoc = null;
        for (CommunityDocument doc : allDocs) {
            if (communityIdStr.equals(doc.getCommunityUid())) { esDoc = doc; break; }
        }
        if (esDoc == null) {
            throw new RuntimeException("Community not found in PostgreSQL or Elasticsearch: " + communityIdStr);
        }
        // Create PostgreSQL record from ES document
        Community community = new Community();
        community.setCommunityUid(esDoc.getCommunityUid());
        community.setCommunityName(esDoc.getCommunityName());
        community.setCommunityType(esDoc.getType());
        community.setInterestCategory(esDoc.getInterestCategory());
        community.setLocation(esDoc.getLocation());
        community.setKeywords(esDoc.getKeywords() != null ? esDoc.getKeywords() : new java.util.HashSet<>());
        community.setCreatedDate(java.time.LocalDateTime.now());
        community.setUpdatedDate(java.time.LocalDateTime.now());
        Community saved = communityRepository.save(community);
        log.info("Synced community from ES to PostgreSQL: id={}, uid={}, name={}", saved.getId(), saved.getCommunityUid(), saved.getCommunityName());
        return saved.getId();
    }

    @PostMapping("/add-member")
    public ResponseEntity<String> addCommunityMember(
            @RequestParam String customerId,
            @RequestParam String communityId,
            @RequestParam(defaultValue = "false") boolean isModerator) {
        log.info("addCommunityMember called with customerId={}, communityId={}, isModerator={}", customerId, communityId, isModerator);
        Long resolvedId = resolveCommunityId(communityId);
        String role = isModerator ? "MODERATOR" : "MEMBER";
        customerCommunityService.updateUserRole(customerId, resolvedId, role);
        return ResponseEntity.ok("User " + customerId + " added to community " + resolvedId + " as " + role.toLowerCase());
    }

    @PostMapping("/leave")
    public ResponseEntity<String> leaveCommunity(
            @RequestParam String customerId,
            @RequestParam String communityId) {
        log.info("leaveCommunity called with customerId={}, communityId={}", customerId, communityId);
        Long resolvedId = resolveCommunityId(communityId);
        customerCommunityService.removeUserFromCommunity(customerId, resolvedId);
        return ResponseEntity.ok("User " + customerId + " removed from community " + resolvedId);
    }

    @GetMapping("/memberships/{customerId}")
    public ResponseEntity<List<CommunityMemberDocument>> getMemberships(@PathVariable String customerId) {
        log.info("getMemberships called with customerId={}", customerId);
        return ResponseEntity.ok(communityMemberSearchRepository.findByCustomerId(customerId));
    }

    @GetMapping("/community/{communityId}/members")
    public ResponseEntity<List<CommunityMemberDocument>> getCommunityMembers(@PathVariable String communityId) {
        return ResponseEntity.ok(communityMemberSearchRepository.findByCommunityId(communityId));
    }

    @GetMapping("/member-of")
    public ResponseEntity<List<Community>> getCommunitiesUserIsMemberOf(@RequestParam String customerId) {
        log.info("member-of called with customerId={}", customerId);
        return ResponseEntity.ok(customerCommunityService.getCommunitiesByRole(customerId, "MEMBER"));
    }

    @GetMapping("/moderator-of")
    public ResponseEntity<List<Community>> getCommunitiesUserIsModeratorOf(@RequestParam String customerId) {
        log.info("moderator-of called with customerId={}", customerId);
        return ResponseEntity.ok(customerCommunityService.getCommunitiesByRole(customerId, "MODERATOR"));
    }

    @PostMapping("/join-as-member")
    public ResponseEntity<String> joinAsMember(@RequestParam String customerId, @RequestParam String communityId) {
        Long resolvedId = resolveCommunityId(communityId);
        customerCommunityService.updateUserRole(customerId, resolvedId, "MEMBER");
        return ResponseEntity.ok("User " + customerId + " joined community " + resolvedId + " as member");
    }

    @PostMapping("/join-as-moderator")
    public ResponseEntity<String> joinAsModerator(@RequestParam String customerId, @RequestParam String communityId) {
        Long resolvedId = resolveCommunityId(communityId);
        customerCommunityService.updateUserRole(customerId, resolvedId, "MODERATOR");
        return ResponseEntity.ok("User " + customerId + " joined community " + resolvedId + " as moderator");
    }
}
