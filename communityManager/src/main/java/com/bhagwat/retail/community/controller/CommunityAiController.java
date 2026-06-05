package com.bhagwat.retail.community.controller;

import com.bhagwat.retail.community.dto.AiSuggestRequest;
import com.bhagwat.retail.community.dto.AiSuggestResponse;
import com.bhagwat.retail.community.service.CommunityAiService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
public class CommunityAiController {

    private final CommunityAiService communityAiService;

    /**
     * POST /api/ai/community-suggest
     *
     * Accepts partial community creation context (name, keywords, type, category,
     * customerId) and returns AI-generated keyword suggestions, community name
     * alternatives, and a personalised insight.
     *
     * Backed by Ollama running locally — no cloud API costs.
     */
    @PostMapping("/community-suggest")
    public ResponseEntity<AiSuggestResponse> suggest(@RequestBody AiSuggestRequest request) {
        return ResponseEntity.ok(communityAiService.suggest(request));
    }
}
