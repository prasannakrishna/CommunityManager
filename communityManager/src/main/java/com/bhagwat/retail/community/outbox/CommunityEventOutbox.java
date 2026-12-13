package com.bhagwat.retail.community.outbox;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Writes community events to {@code community_outbox} in the caller's transaction, so the event exists if and only if the change committed.
 * {@link CommunityOutboxRelay} publishes the rows after commit. The event is the envelope other Commart events use:
 * eventId, eventType, source, timestamp and the business payload.
 */
@Component
public class CommunityEventOutbox {
    private final JdbcTemplate jdbc;
    private final ObjectMapper mapper;

    public CommunityEventOutbox(JdbcTemplate jdbc, ObjectMapper mapper) {
        this.jdbc = jdbc;
        this.mapper = mapper;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void enqueue(String topic, String key, String eventType, Map<String, Object> payload) {
        String eventId = UUID.randomUUID().toString();
        Map<String, Object> envelope = new LinkedHashMap<>();
        envelope.put("eventId", eventId);
        envelope.put("eventType", eventType);
        envelope.put("source", "communityManager");
        envelope.put("timestamp", Instant.now().toString());
        envelope.put("payload", payload);
        String json;
        try {
            json = mapper.writeValueAsString(envelope);
        } catch (Exception e) {
            throw new IllegalStateException("Cannot serialise " + eventType + " for the outbox", e);
        }
        jdbc.update("INSERT INTO community_outbox (topic, message_key, event_id, event_type, payload, created_at, attempts) VALUES (?, ?, ?, ?, ?, ?, 0)",
                topic, key, eventId, eventType, json, Timestamp.from(Instant.now()));
    }
}
