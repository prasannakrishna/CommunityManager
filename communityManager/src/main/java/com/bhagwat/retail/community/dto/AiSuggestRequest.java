package com.bhagwat.retail.community.dto;

import lombok.Data;

import java.util.List;

@Data
public class AiSuggestRequest {
    /** UUID of the logged-in customer — used to fetch their existing communities */
    private String customerId;
    /** Community name the user has typed so far */
    private String communityName;
    /** Keywords the user has already entered */
    private List<String> keywords;
    /** CommunityType enum value, e.g. REGIONAL */
    private String communityType;
    /** InterestCategory enum value, e.g. FOOD_AND_BEVERAGES */
    private String interestCategory;
}
