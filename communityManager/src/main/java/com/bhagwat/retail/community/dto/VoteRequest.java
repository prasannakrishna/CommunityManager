package com.bhagwat.retail.community.dto;

import com.bhagwat.retail.community.entity.CommunityWallVote.VoteType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class VoteRequest {

    @NotBlank
    private String userId;

    @NotNull
    private VoteType voteType;   // UPVOTE | DOWNVOTE
}
