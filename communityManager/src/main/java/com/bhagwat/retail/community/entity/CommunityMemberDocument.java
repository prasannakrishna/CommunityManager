package com.bhagwat.retail.community.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.elasticsearch.annotations.DateFormat;
import org.springframework.data.elasticsearch.annotations.Document;
import org.springframework.data.elasticsearch.annotations.Field;
import org.springframework.data.elasticsearch.annotations.FieldType;

import java.time.Instant;

/**
 * Elasticsearch document tracking community membership.
 *
 * Facebook-style pattern:
 *   - One document per (community, customer) pair
 *   - isModerator flag drives permission checks
 *   - joinedDate enables sorted member lists
 *
 * Supports queries:
 *   - "all members of community X"      → findByCommunityId
 *   - "all communities customer Y is in" → findByCustomerId
 *   - "is customer Y a moderator?"       → findByCommunityIdAndCustomerId
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(indexName = "community_members", createIndex = true)
public class CommunityMemberDocument {

    @Id
    private String id;

    @Field(type = FieldType.Keyword)
    private String communityId;

    @Field(type = FieldType.Keyword)
    private String communityUid;

    @Field(type = FieldType.Text, analyzer = "standard")
    private String communityName;

    @Field(type = FieldType.Keyword)
    private String customerId;

    @Field(type = FieldType.Boolean)
    private boolean isModerator;

    @Field(type = FieldType.Date, format = DateFormat.date_hour_minute_second)
    private Instant joinedDate;
}
