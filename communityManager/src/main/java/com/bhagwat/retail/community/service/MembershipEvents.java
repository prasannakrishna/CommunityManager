package com.bhagwat.retail.community.service;

import com.bhagwat.retail.community.entity.Community;
import com.bhagwat.retail.community.entity.CustomerCommunityMapping;
import com.bhagwat.retail.community.outbox.CommunityEventOutbox;
import com.bhagwat.retail.community.repository.CustomerCommunityMappingRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Tells everyone who follows {@value #TOPIC} who is in which community: USER_JOINED_COMMUNITY when a customer joins, creates a community (the creator is its first moderator) or
 * changes role, USER_LEFT_COMMUNITY when a customer leaves. The event goes to the outbox in the caller's transaction, so it exists exactly when the membership change committed.
 * It is keyed by customer, so one customer's changes reach a follower in the order they happened. {@code occurredAt} (epoch ms) lets a follower ignore an event older
 * than what it already knows.
 */
@Service
@RequiredArgsConstructor
public class MembershipEvents {
    /** The platform's registered topic for membership changes (TopicRegistry.COMMUNITY_MEMBERSHIP_CHANGED). */
    public static final String TOPIC = "community.membership.changed";
    private final CommunityEventOutbox outbox;
    private final CustomerCommunityMappingRepository mappings;
    private final TransactionTemplate tx;

    /** Must run inside the transaction that changed the membership. */
    public void joined(Community community, UUID customerId, CustomerCommunityMapping.Role role, String memberCode) {
        send("USER_JOINED_COMMUNITY", community.getId(), community.getCommunityName(), customerId, role.name(), memberCode, Instant.now());
    }

    /** Must run inside the transaction that removed the membership. */
    public void left(Long communityId, String communityName, UUID customerId) {
        send("USER_LEFT_COMMUNITY", communityId, communityName, customerId, null, null, Instant.now());
    }

    private void send(String type, Long communityId, String communityName, UUID customerId, String role, String memberCode, Instant at) {
        Map<String, Object> p = new LinkedHashMap<>();
        p.put("communityId", String.valueOf(communityId));
        p.put("communityName", communityName);
        p.put("customerId", customerId.toString());
        if (role != null) { p.put("role", role); p.put("moderator", "MODERATOR".equals(role)); }
        if (memberCode != null) p.put("memberCode", memberCode);
        p.put("occurredAt", at.toEpochMilli());
        outbox.enqueue(TOPIC, customerId.toString(), type, p);
    }

    /**
     * Sends USER_JOINED_COMMUNITY again for every membership that exists now, for followers that were not listening when the customers joined (a new follower, a rebuilt read
     * model). A follower applies an event it already has without harm. Done in batches, each in its own transaction.
     */
    public int republishAll() {
        int sent = 0;
        for (int page = 0; ; page++) {
            final int pageNo = page;
            Integer n = tx.execute(s -> {
                Page<CustomerCommunityMapping> rows = mappings.findAll(PageRequest.of(pageNo, 500, org.springframework.data.domain.Sort.by("id")));
                rows.forEach(m -> joined(m.getCommunity(), m.getCustomerId(), m.getRole(), m.getMemberCode()));
                return rows.getNumberOfElements();
            });
            if (n == null || n == 0) break;
            sent += n;
            if (n < 500) break;
        }
        return sent;
    }
}
