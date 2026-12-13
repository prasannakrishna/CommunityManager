package com.bhagwat.retail.community.service;

import com.bhagwat.retail.community.entity.Community;
import com.bhagwat.retail.community.entity.CommunityMemberDocument;
import com.bhagwat.retail.community.entity.CustomerCommunityMapping;
import com.bhagwat.retail.community.repository.CommunityMemberSearchRepository;
import com.bhagwat.retail.community.repository.CommunityRepository;
import com.bhagwat.retail.community.repository.CustomerCommunityMappingRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CustomerCommunityService {

    private final CustomerCommunityMappingRepository customerCommunityMappingRepository;
    private final CommunityMemberSearchRepository communityMemberSearchRepository;
    private final CommunityRepository communityRepository;
    private final MembershipEvents membershipEvents;
    private final MemberCodes memberCodes;

    public List<Community> getCommunitiesByRole(String customerIdStr, String roleName) {
        UUID customerId;
        try { customerId = UUID.fromString(customerIdStr); }
        catch (IllegalArgumentException e) { return List.of(); }
        CustomerCommunityMapping.Role role = CustomerCommunityMapping.Role.valueOf(roleName.toUpperCase());
        return customerCommunityMappingRepository.findByCustomerIdAndRole(customerId, role)
                .stream()
                .map(CustomerCommunityMapping::getCommunity)
                .collect(Collectors.toList());
    }

    /**
     * Adds or updates a member in a community (PostgreSQL + Elasticsearch).
     * This is the primary entry point for adding members — used by
     * join-as-member, join-as-moderator, and the new addCommunityMember endpoint.
     */
    @Transactional
    public void updateUserRole(String customerIdStr, Long communityId, String roleName) {
        UUID customerId;
        try { customerId = UUID.fromString(customerIdStr); }
        catch (IllegalArgumentException e) { throw new RuntimeException("Invalid customer ID format: " + customerIdStr); }
        Community community = communityRepository.findById(communityId)
                .orElseThrow(() -> new RuntimeException("Community not found with ID: " + communityId));

        CustomerCommunityMapping.Role role = CustomerCommunityMapping.Role.valueOf(roleName.toUpperCase());
        boolean isModerator = role == CustomerCommunityMapping.Role.MODERATOR;

        // Upsert PostgreSQL mapping
        CustomerCommunityMapping mapping = customerCommunityMappingRepository
                .findByCustomerIdAndCommunityId(customerId, communityId)
                .orElseGet(() -> {
                    CustomerCommunityMapping m = new CustomerCommunityMapping();
                    m.setCustomerId(customerId);
                    m.setCommunity(community);
                    m.setJoinedDate(Instant.now());
                    return m;
                });
        mapping.setRole(role);
        String memberCode = memberCodes.ensureOn(mapping);     // the code is assigned once; a role change or a rejoin keeps it
        customerCommunityMappingRepository.save(mapping);
        membershipEvents.joined(community, customerId, role, memberCode);

        // Upsert Elasticsearch community_members document
        String communityIdStr = String.valueOf(communityId);

        CommunityMemberDocument doc = communityMemberSearchRepository
                .findByCommunityIdAndCustomerId(communityIdStr, customerIdStr)
                .orElse(CommunityMemberDocument.builder()
                        .communityId(communityIdStr)
                        .communityName(community.getCommunityName())
                        .customerId(customerIdStr)
                        .joinedDate(Instant.now())
                        .build());
        doc.setModerator(isModerator);
        communityMemberSearchRepository.save(doc);
    }

    @Transactional
    public void removeUserFromCommunity(String customerIdStr, Long communityId) {
        UUID customerId;
        try { customerId = UUID.fromString(customerIdStr); }
        catch (IllegalArgumentException e) { throw new RuntimeException("Invalid customer ID format: " + customerIdStr); }
        boolean wasMember = customerCommunityMappingRepository.findByCustomerIdAndCommunityId(customerId, communityId).isPresent();
        customerCommunityMappingRepository.deleteByCustomerIdAndCommunityId(customerId, communityId);
        if (wasMember) {
            String name = communityRepository.findById(communityId).map(Community::getCommunityName).orElse(null);
            membershipEvents.left(communityId, name, customerId);
        }
        communityMemberSearchRepository.deleteByCommunityIdAndCustomerId(
                String.valueOf(communityId), customerId.toString());
    }
}
