package com.bhagwat.retail.community.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.elasticsearch.annotations.*;

import java.time.Instant;
import java.util.Set;

/**
 * Elasticsearch document representing a product available in the community catalog.
 * Populated asynchronously via the product-created-topic Kafka event from inventoryService.
 *
 * Enables:
 *   - Full-text product search by name
 *   - Keyword-based filtering (matches community interest areas)
 *   - Seller-based filtering
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(indexName = "community_products", createIndex = true)
public class CommunityProductCatalogDocument {

    @Id
    private String id;

    @Field(type = FieldType.Keyword)
    private String productId;

    @Field(type = FieldType.Text, analyzer = "standard")
    private String productName;

    @Field(type = FieldType.Keyword)
    private String sellerId;

    // Text for fuzzy/full-text search, Keyword suffix for exact filtering
    @MultiField(
            mainField = @Field(type = FieldType.Text, analyzer = "standard"),
            otherFields = {
                    @InnerField(suffix = "keyword", type = FieldType.Keyword)
            }
    )
    private Set<String> keywords;

    @Field(type = FieldType.Date, format = DateFormat.date_hour_minute_second)
    private Instant createdAt;
}
