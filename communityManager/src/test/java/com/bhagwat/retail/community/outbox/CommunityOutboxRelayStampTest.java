package com.bhagwat.retail.community.outbox;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/** The relay is where a community event leaves the service: a flat payload gets the event standard's eventId and occurredAt from its outbox row. */
class CommunityOutboxRelayStampTest {
    @Test
    @SuppressWarnings("unchecked")
    void aFlatEventLeavesWithItsRowIdAndCreationTime() throws Exception {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        when(jdbc.query(anyString(), any(RowMapper.class), any())).thenReturn(List.of(
                new CommunityOutboxRelay.Row(41L, "community.created", "c1", "{\"communityId\":\"c1\"}", Instant.parse("2026-12-12T09:00:00Z"))));
        List<String> sent = new ArrayList<>();
        CommunityOutboxRelay relay = new CommunityOutboxRelay(jdbc, mock(TransactionTemplate.class), (t, k, p) -> sent.add(p), 100, true);
        assertEquals(1, relay.relayBatch());
        var n = new ObjectMapper().readTree(sent.get(0));
        assertEquals("community-41", n.get("eventId").asText());
        assertEquals("2026-12-12T09:00:00Z", n.get("occurredAt").asText());
        assertEquals("c1", n.get("communityId").asText());
    }
}
