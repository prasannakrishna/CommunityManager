package com.bhagwat.retail.community.entity;

import com.bhagwat.retail.community.enums.CommunityType;
import com.bhagwat.retail.community.enums.InterestCategory;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Transient;
import org.springframework.data.elasticsearch.annotations.*;
import org.springframework.data.elasticsearch.core.suggest.Completion;

import java.time.Instant;
import java.util.Set;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Document(indexName = "communities", createIndex = false)
public class CommunityDocument {

    @Id
    private String id;

    @Field(type = FieldType.Text, analyzer = "standard")
    private String communityName;

    @Field(type = FieldType.Keyword)
    private String communityUid;

    @Field(type = FieldType.Keyword)
    private CommunityType type;

    @Field(type = FieldType.Keyword)
    private InterestCategory interestCategory;

    @Field(type = FieldType.Text, analyzer = "standard")
    private String location;

    @Field(type = FieldType.Date, format = DateFormat.date_hour_minute_second)
    private Instant createdDate;

    @Field(type = FieldType.Date, format = DateFormat.date_hour_minute_second)
    private Instant updatedDate;

    // Text for fuzzy search, Keyword for filtering
    @MultiField(
            mainField = @Field(type = FieldType.Text, analyzer = "standard"),
            otherFields = {
                    @InnerField(suffix = "keyword", type = FieldType.Keyword)
            }
    )
    private Set<String> keywords;

    @CompletionField(maxInputLength = 100)
    private Completion suggest;

    @Transient // Not persisted in Elasticsearch
    private float score;
}
