package com.bhagwat.retail.community.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.util.List;

@Data
public class CreateWallPostRequest {

    @NotBlank
    private String communityId;

    @NotBlank
    private String authorId;

    private String authorName;

    @NotBlank
    private String productId;

    private String productName;

    @NotBlank
    private String reviewText;

    @Min(1) @Max(5)
    private int rating;

    private String mediaUrl;

    private String mediaType;   // "image" or "video"

    private List<String> keywords;
}
