package com.bhagwat.retail.community.service;

import com.bhagwat.retail.community.entity.Community;
import com.bhagwat.retail.community.entity.CustomerCommunityMapping;
import com.bhagwat.retail.community.outbox.CommunityEventOutbox;
import com.bhagwat.retail.community.repository.CommunityMemberSearchRepository;
import com.bhagwat.retail.community.repository.CommunityRepository;
import com.bhagwat.retail.community.repository.CustomerCommunityMappingRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionTemplate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/** Joining, creating a community, changing role and leaving each tell the followers, once, keyed by customer; leaving when not a member tells nobody. */
class MembershipEventsTest {
    private CommunityEventOutbox outbox;
    private CustomerCommunityMappingRepository mappings;
    private CommunityRepository communities;
    private MembershipEvents events;
    private MemberCodes codes;
    private CustomerCommunityService service;
    private final UUID customer = UUID.randomUUID();
    private Community community;

    @BeforeEach
    void setUp() {
        outbox = mock(CommunityEventOutbox.class);
        mappings = mock(CustomerCommunityMappingRepository.class);
        communities = mock(CommunityRepository.class);
        TransactionTemplate tx = mock(TransactionTemplate.class);
        when(tx.execute(any())).thenAnswer(i -> ((TransactionCallback<?>) i.getArgument(0)).doInTransaction(mock(TransactionStatus.class)));
        events = new MembershipEvents(outbox, mappings, tx);
        codes = mock(MemberCodes.class);
        when(codes.ensureOn(any())).thenReturn("M0007");
        service = new CustomerCommunityService(mappings, mock(CommunityMemberSearchRepository.class), communities, events, codes);
        community = new Community();
        community.setId(42L);
        community.setCommunityName("Sirsi Areca");
        when(communities.findById(42L)).thenReturn(Optional.of(community));
        when(communityMemberSearchRepository().findByCommunityIdAndCustomerId(any(), any())).thenReturn(Optional.empty());
    }

    private CommunityMemberSearchRepository search;
    private CommunityMemberSearchRepository communityMemberSearchRepository() {
        if (search == null) search = mock(CommunityMemberSearchRepository.class);
        return search;
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> sent(String type) {
        ArgumentCaptor<Map<String, Object>> p = ArgumentCaptor.forClass(Map.class);
        verify(outbox).enqueue(eq(MembershipEvents.TOPIC), eq(customer.toString()), eq(type), p.capture());
        return p.getValue();
    }

    @Test
    void joiningTellsTheFollowersWhoJoinedWhatAndInWhichRole() {
        service = new CustomerCommunityService(mappings, communityMemberSearchRepository(), communities, events, codes);
        when(mappings.findByCustomerIdAndCommunityId(customer, 42L)).thenReturn(Optional.empty());
        service.updateUserRole(customer.toString(), 42L, "MEMBER");
        Map<String, Object> p = sent("USER_JOINED_COMMUNITY");
        assertEquals("42", p.get("communityId"));
        assertEquals(customer.toString(), p.get("customerId"));
        assertEquals("MEMBER", p.get("role"));
        assertEquals("M0007", p.get("memberCode"));
        assertEquals("Sirsi Areca", p.get("communityName"));
        assertTrue(p.get("occurredAt") instanceof Long);
    }

    @Test
    void leavingTellsTheFollowersOnlyWhenTheCustomerWasAMember() {
        service = new CustomerCommunityService(mappings, communityMemberSearchRepository(), communities, events, codes);
        when(mappings.findByCustomerIdAndCommunityId(customer, 42L)).thenReturn(Optional.empty());
        service.removeUserFromCommunity(customer.toString(), 42L);
        verifyNoInteractions(outbox);

        when(mappings.findByCustomerIdAndCommunityId(customer, 42L)).thenReturn(Optional.of(new CustomerCommunityMapping()));
        service.removeUserFromCommunity(customer.toString(), 42L);
        Map<String, Object> p = sent("USER_LEFT_COMMUNITY");
        assertEquals("42", p.get("communityId"));
        assertFalse(p.containsKey("role"));
    }

    @Test
    void aCommunityCreatorIsAnnouncedAsItsFirstModerator() {
        events.joined(community, customer, CustomerCommunityMapping.Role.MODERATOR, "M0001");
        assertEquals("MODERATOR", sent("USER_JOINED_COMMUNITY").get("role"));
    }

    @Test
    void republishSendsEveryExistingMembershipAsJoined() {
        CustomerCommunityMapping m = new CustomerCommunityMapping();
        m.setCommunity(community); m.setCustomerId(customer); m.setRole(CustomerCommunityMapping.Role.MEMBER);
        when(mappings.findAll(any(Pageable.class))).thenReturn(new PageImpl<>(List.of(m)));
        assertEquals(1, events.republishAll());
        assertEquals("MEMBER", sent("USER_JOINED_COMMUNITY").get("role"));
    }
}
