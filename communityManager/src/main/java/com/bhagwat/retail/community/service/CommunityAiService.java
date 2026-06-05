package com.bhagwat.retail.community.service;

import com.bhagwat.retail.community.dto.AiSuggestRequest;
import com.bhagwat.retail.community.dto.AiSuggestResponse;
import com.bhagwat.retail.community.entity.Community;
import com.bhagwat.retail.community.repository.CustomerCommunityMappingRepository;
import com.bhagwat.retail.community.repository.SearchKeyWordsRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class CommunityAiService {

    private final ChatModel chatModel;
    private final CustomerCommunityMappingRepository customerCommunityMappingRepository;
    private final SearchKeyWordsRepository searchKeyWordsRepository;
    private final ObjectMapper objectMapper;

    public AiSuggestResponse suggest(AiSuggestRequest req) {

        // 1. Fetch user's communities to understand their interests
        List<Community> userCommunities = new ArrayList<>();
        if (req.getCustomerId() != null && !req.getCustomerId().isBlank()) {
            try {
                UUID customerId = UUID.fromString(req.getCustomerId());
                userCommunities = customerCommunityMappingRepository.findCommunitiesByCustomerId(customerId);
            } catch (IllegalArgumentException e) {
                log.warn("Invalid customerId format: {}", req.getCustomerId());
            }
        }

        // 2. Pull up to 30 popular platform keywords as extra context
        List<String> popularKeywords = searchKeyWordsRepository
                .findAll(PageRequest.of(0, 30))
                .stream()
                .map(sk -> sk.getSearchKey())
                .collect(Collectors.toList());

        // 3. Build prompt and call Ollama
        String promptText = buildPrompt(req, userCommunities, popularKeywords);
        log.debug("AI prompt:\n{}", promptText);

        String rawResponse = chatModel.call(new Prompt(promptText))
                .getResult()
                .getOutput()
                .getText();

        log.debug("AI raw response: {}", rawResponse);

        // 4. Parse and return
        return parseResponse(rawResponse);
    }

    // ── Prompt builder ─────────────────────────────────────────────────────────

    private String buildPrompt(AiSuggestRequest req,
                                List<Community> userCommunities,
                                List<String> popularKeywords) {
        StringBuilder sb = new StringBuilder();
        sb.append("You are a community creation assistant for Commart, an Indian e-commerce platform.\n\n");

        // User's existing community context
        if (!userCommunities.isEmpty()) {
            sb.append("User's existing communities:\n");
            for (Community c : userCommunities) {
                sb.append("- ").append(c.getCommunityName());
                if (c.getCommunityType() != null) {
                    sb.append(" (type: ").append(c.getCommunityType()).append(")");
                }
                if (c.getInterestCategory() != null) {
                    sb.append(" [category: ").append(c.getInterestCategory()).append("]");
                }
                if (!c.getKeywords().isEmpty()) {
                    sb.append(" | keywords: ").append(String.join(", ", c.getKeywords()));
                }
                sb.append("\n");
            }
        } else {
            sb.append("User has no existing communities yet.\n");
        }

        // Popular platform keywords
        if (!popularKeywords.isEmpty()) {
            sb.append("\nPopular keywords on the platform: ")
              .append(String.join(", ", popularKeywords))
              .append("\n");
        }

        // What the user is currently creating
        List<String> enteredKeywords = req.getKeywords() == null ? new ArrayList<>() :
                req.getKeywords().stream()
                   .filter(k -> k != null && !k.isBlank())
                   .collect(Collectors.toList());

        sb.append("\nUser is creating a new community:\n");
        sb.append("- Name typed: \"")
          .append(req.getCommunityName() != null ? req.getCommunityName() : "")
          .append("\"\n");
        sb.append("- Community type: ")
          .append(req.getCommunityType() != null ? req.getCommunityType() : "not selected")
          .append("\n");
        sb.append("- Interest category: ")
          .append(req.getInterestCategory() != null ? req.getInterestCategory() : "not selected")
          .append("\n");
        sb.append("- Keywords entered so far: ")
          .append(enteredKeywords.isEmpty() ? "none" : String.join(", ", enteredKeywords))
          .append("\n\n");

        sb.append("Respond with ONLY a valid JSON object — no explanation, no markdown, no code blocks:\n");
        sb.append("{\n");
        sb.append("  \"suggestedKeywords\": [\"keyword1\", \"keyword2\", \"keyword3\", \"keyword4\", \"keyword5\"],\n");
        sb.append("  \"suggestedNames\": [\"Community Name 1\", \"Community Name 2\", \"Community Name 3\"],\n");
        sb.append("  \"insight\": \"One sentence insight about this community and its fit with the user's existing interests.\"\n");
        sb.append("}\n\n");
        sb.append("Rules:\n");
        sb.append("- suggestedKeywords: lowercase, 3-17 characters, use hyphens instead of spaces, must NOT duplicate the user's already-entered keywords\n");
        sb.append("- suggestedNames: catchy, specific, Indian-context community names\n");
        sb.append("- insight: reference the user's existing communities or interests if available\n");
        sb.append("- output ONLY the JSON object, nothing else\n");

        return sb.toString();
    }

    // ── Response parser ────────────────────────────────────────────────────────

    private AiSuggestResponse parseResponse(String raw) {
        try {
            String cleaned = raw == null ? "" : raw.trim();

            // Strip markdown code fences if the model wraps output in ```json ... ```
            if (cleaned.startsWith("```")) {
                cleaned = cleaned.replaceAll("(?s)^```[a-zA-Z]*\\n?", "")
                                 .replaceAll("(?s)```\\s*$", "")
                                 .trim();
            }

            // Find the outermost JSON object
            int start = cleaned.indexOf('{');
            int end   = cleaned.lastIndexOf('}');
            if (start >= 0 && end > start) {
                cleaned = cleaned.substring(start, end + 1);
            }

            return objectMapper.readValue(cleaned, AiSuggestResponse.class);

        } catch (Exception e) {
            log.error("Failed to parse AI response: {}", raw, e);
            AiSuggestResponse fallback = new AiSuggestResponse();
            fallback.setSuggestedKeywords(List.of());
            fallback.setSuggestedNames(List.of());
            fallback.setInsight("Could not generate suggestions at this time. Try adding more keywords.");
            return fallback;
        }
    }
}
