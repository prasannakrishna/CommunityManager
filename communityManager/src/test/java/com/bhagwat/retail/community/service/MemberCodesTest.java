package com.bhagwat.retail.community.service;

import com.bhagwat.retail.community.entity.Community;
import com.bhagwat.retail.community.entity.CommunityMemberCode;
import com.bhagwat.retail.community.entity.CustomerCommunityMapping;
import com.bhagwat.retail.community.repository.CommunityMemberCodeRepository;
import com.bhagwat.retail.community.repository.CommunityRepository;
import com.bhagwat.retail.community.repository.CustomerCommunityMappingRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Pageable;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Member codes: assigned once per (community, customer), per-community sequence, a rejoin keeps its code, codes are unique, the backfill is idempotent and ordered. */
class MemberCodesTest {
    private final List<CommunityMemberCode> ledgerRows = new ArrayList<>();
    private final List<CustomerCommunityMapping> mappingRows = new ArrayList<>();
    private MemberCodes codes;
    private Community a, b;

    @BeforeEach
    void setUp() {
        CommunityMemberCodeRepository ledger = mock(CommunityMemberCodeRepository.class);
        when(ledger.findByCommunityIdAndCustomerId(any(), any())).thenAnswer(i -> ledgerRows.stream()
                .filter(r -> r.getCommunityId().equals(i.getArgument(0)) && r.getCustomerId().equals(i.getArgument(1))).findFirst());
        when(ledger.maxSeq(any())).thenAnswer(i -> ledgerRows.stream().filter(r -> r.getCommunityId().equals(i.getArgument(0))).mapToInt(CommunityMemberCode::getSeq).max().orElse(0));
        when(ledger.save(any(CommunityMemberCode.class))).thenAnswer(i -> { CommunityMemberCode r = i.getArgument(0); ledgerRows.add(r); return r; });
        CommunityRepository communities = mock(CommunityRepository.class);
        CustomerCommunityMappingRepository mappings = mock(CustomerCommunityMappingRepository.class);
        when(mappings.findWithoutMemberCode(any(Pageable.class))).thenAnswer(i -> mappingRows.stream().filter(m -> m.getMemberCode() == null)
                .sorted(Comparator.comparing(CustomerCommunityMapping::getJoinedDate).thenComparing(CustomerCommunityMapping::getId)).limit(((Pageable) i.getArgument(0)).getPageSize()).toList());
        when(mappings.save(any(CustomerCommunityMapping.class))).thenAnswer(i -> i.getArgument(0));
        TransactionTemplate tx = mock(TransactionTemplate.class);
        when(tx.execute(any())).thenAnswer(i -> ((TransactionCallback<?>) i.getArgument(0)).doInTransaction(mock(TransactionStatus.class)));
        codes = new MemberCodes(ledger, communities, mappings, tx);
        a = community(1L); b = community(2L);
    }

    private static Community community(long id) { Community c = new Community(); c.setId(id); c.setCommunityName("C" + id); return c; }

    private CustomerCommunityMapping mapping(long id, Community c, UUID customer, long joinedSecond) {
        CustomerCommunityMapping m = new CustomerCommunityMapping();
        m.setId(id); m.setCommunity(c); m.setCustomerId(customer); m.setRole(CustomerCommunityMapping.Role.MEMBER); m.setJoinedDate(Instant.ofEpochSecond(joinedSecond));
        mappingRows.add(m);
        return m;
    }

    @Test
    void codesAreMPlusAZeroPaddedPerCommunityNumber() {
        assertEquals("M0001", codes.assign(a, UUID.randomUUID()));
        assertEquals("M0002", codes.assign(a, UUID.randomUUID()));
        assertEquals("M0001", codes.assign(b, UUID.randomUUID()), "each community counts from 1");
        assertEquals("M10000", MemberCodes.format(10000), "more than 4 digits still gives distinct codes");
    }

    @Test
    void aMemberKeepsItsCodeWhenAssignedAgainAndOnARoleChange() {
        UUID u = UUID.randomUUID();
        String first = codes.assign(a, u);
        codes.assign(a, UUID.randomUUID());
        CustomerCommunityMapping m = mapping(1, a, u, 1);
        assertEquals(first, codes.ensureOn(m));
        m.setRole(CustomerCommunityMapping.Role.MODERATOR);
        assertEquals(first, codes.ensureOn(m), "a role change does not change the code");
        assertEquals(2, ledgerRows.size());
    }

    @Test
    void aCustomerWhoLeavesAndRejoinsGetsTheSameCodeAndNobodyElseGetsIt() {
        UUID u = UUID.randomUUID(), other = UUID.randomUUID();
        CustomerCommunityMapping before = mapping(1, a, u, 1);
        String code = codes.ensureOn(before);
        mappingRows.clear();                                  // leaves: the mapping row is gone, the ledger stays
        assertEquals("M0002", codes.assign(a, other), "the vacated number is not reused");
        CustomerCommunityMapping again = mapping(5, a, u, 9);  // rejoins
        assertEquals(code, codes.ensureOn(again));
        assertEquals(Optional.of(code), codes.find(1L, u));
        assertTrue(codes.find(2L, u).isEmpty(), "the code belongs to this community only");
    }

    @Test
    void codesAreUniquePerCommunityAcrossManyMembers() {
        for (int i = 0; i < 300; i++) codes.assign(i % 3 == 0 ? b : a, UUID.randomUUID());
        for (Community c : List.of(a, b)) {
            List<String> mine = ledgerRows.stream().filter(r -> r.getCommunityId().equals(c.getId())).map(CommunityMemberCode::getMemberCode).toList();
            assertEquals(mine.size(), new HashSet<>(mine).size());
        }
    }

    @Test
    void backfillGivesEveryMembershipACodeOldestFirstAndASecondRunChangesNothing() {
        UUID u1 = UUID.randomUUID(), u2 = UUID.randomUUID(), u3 = UUID.randomUUID(), u4 = UUID.randomUUID();
        mapping(10, a, u1, 300); mapping(11, a, u2, 100); mapping(12, a, u3, 100); mapping(13, b, u4, 50);
        int n = codes.backfill();
        assertEquals(4, n);
        Map<Long, String> byId = mappingRows.stream().collect(Collectors.toMap(CustomerCommunityMapping::getId, CustomerCommunityMapping::getMemberCode));
        assertEquals("M0001", byId.get(11L), "joined first");
        assertEquals("M0002", byId.get(12L), "same time: lower id first");
        assertEquals("M0003", byId.get(10L));
        assertEquals("M0001", byId.get(13L));
        Map<Long, String> snapshot = new HashMap<>(byId);
        int ledgerSize = ledgerRows.size();
        assertEquals(0, codes.backfill(), "second run: nothing to do");
        assertEquals(ledgerSize, ledgerRows.size());
        assertEquals(snapshot, mappingRows.stream().collect(Collectors.toMap(CustomerCommunityMapping::getId, CustomerCommunityMapping::getMemberCode)));
    }

    @Test
    void backfillUsesTheLedgerCodeOfAMemberWhoseRowLostIt() {
        UUID u = UUID.randomUUID();
        String code = codes.assign(a, u);
        mapping(1, a, u, 1);
        assertEquals(1, codes.backfill());
        assertEquals(code, mappingRows.get(0).getMemberCode());
        assertEquals(1, ledgerRows.size());
    }
}
