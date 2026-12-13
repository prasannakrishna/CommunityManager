package com.bhagwat.retail.community.service;

import com.bhagwat.retail.community.entity.Community;
import com.bhagwat.retail.community.entity.CommunityMemberCode;
import com.bhagwat.retail.community.entity.CustomerCommunityMapping;
import com.bhagwat.retail.community.repository.CommunityMemberCodeRepository;
import com.bhagwat.retail.community.repository.CommunityRepository;
import com.bhagwat.retail.community.repository.CustomerCommunityMappingRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Member codes: an opaque per-community identifier (M0042) of a member, printed on the package label instead of anything about the customer.
 * <ul>
 *   <li>Assigned ONCE, when the customer first joins the community: number = the community's highest number so far + 1, so numbers are never reused.</li>
 *   <li>Kept in a ledger ({@link CommunityMemberCode}) that outlives the membership row: leaving and rejoining gives the same code back; a role change does not touch it.</li>
 *   <li>Handed out under a lock on the community row, and guarded by unique constraints on (community, customer), (community, number) and (community, code).</li>
 *   <li>{@link #backfill} gives every membership that has no code one, oldest first (joined date, then id), in batches; it runs at startup and may be run again at any time.</li>
 * </ul>
 * Callers run {@link #assign} inside the transaction that changes the membership.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class MemberCodes {
    static final int BATCH = 500;

    private final CommunityMemberCodeRepository ledger;
    private final CommunityRepository communities;
    private final CustomerCommunityMappingRepository mappings;
    private final TransactionTemplate tx;

    /** "M" + the number, zero-padded to 4 digits. */
    public static String format(int seq) { return String.format("M%04d", seq); }

    /** The member's code, assigned now when the customer has never had one in this community. Must run inside a transaction. */
    public String assign(Community community, UUID customerId) {
        Long communityId = community.getId();
        Optional<CommunityMemberCode> have = ledger.findByCommunityIdAndCustomerId(communityId, customerId);
        if (have.isPresent()) return have.get().getMemberCode();
        communities.lockById(communityId);                        // one customer at a time per community
        have = ledger.findByCommunityIdAndCustomerId(communityId, customerId);   // someone may have assigned while we waited
        if (have.isPresent()) return have.get().getMemberCode();
        int seq = ledger.maxSeq(communityId) + 1;
        CommunityMemberCode row = new CommunityMemberCode(null, communityId, customerId, seq, format(seq), Instant.now());
        return ledger.save(row).getMemberCode();
    }

    /** Code of a mapping row: stored on it when missing. */
    public String ensureOn(CustomerCommunityMapping mapping) {
        String code = assign(mapping.getCommunity(), mapping.getCustomerId());
        if (!code.equals(mapping.getMemberCode())) mapping.setMemberCode(code);
        return code;
    }

    public Optional<String> find(Long communityId, UUID customerId) {
        return ledger.findByCommunityIdAndCustomerId(communityId, customerId).map(CommunityMemberCode::getMemberCode);
    }

    /** Gives every membership without a code its code, batch by batch (each batch in its own transaction). Returns how many were given one now; a second run returns 0. */
    public int backfill() {
        int done = 0;
        while (true) {
            Integer n = tx.execute(s -> {
                List<CustomerCommunityMapping> rows = mappings.findWithoutMemberCode(PageRequest.of(0, BATCH));
                for (CustomerCommunityMapping m : rows) { ensureOn(m); mappings.save(m); }
                return rows.size();
            });
            if (n == null || n == 0) break;
            done += n;
        }
        return done;
    }

    /** At startup every membership that has no code gets one (idempotent). A failure is logged and does not stop the service: it is retried at the next start. */
    @EventListener(ApplicationReadyEvent.class)
    public void backfillAtStartup() {
        try {
            int n = backfill();
            log.info("Member codes: {} membership(s) given a code at startup", n);
        } catch (RuntimeException e) {
            log.error("Member code backfill failed (will be retried at the next start): {}", e.toString());
        }
    }
}
