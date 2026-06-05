package com.bhagwat.retail.community.dto;

import lombok.Data;

import java.util.List;

@Data
public class AiSuggestResponse {
    /** Up to 5 keyword suggestions the user hasn't entered yet */
    private List<String> suggestedKeywords;
    /** Up to 3 community name alternatives */
    private List<String> suggestedNames;
    /** One-sentence insight about this community and the user's interests */
    private String insight;
}
