package com.bhagwat.retail.community.controller;

import com.bhagwat.retail.community.entity.CommunityNeedsAttention;
import com.bhagwat.retail.community.repository.CommunityNeedsAttentionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/community-attention")
@RequiredArgsConstructor
public class NeedsAttentionController {

    private final CommunityNeedsAttentionRepository repo;

    @GetMapping
    public ResponseEntity<List<CommunityNeedsAttention>> list(
            @RequestParam(defaultValue = "PENDING") String status) {
        return ResponseEntity.ok(repo.findByStatusOrderByCreatedAtDesc(status));
    }

    @PutMapping("/{id}/resolve")
    public ResponseEntity<CommunityNeedsAttention> resolve(
            @PathVariable Long id, @RequestBody Map<String, String> body) {
        CommunityNeedsAttention item = repo.findById(id)
                .orElseThrow(() -> new RuntimeException("Not found: " + id));
        item.setStatus(body.getOrDefault("status", "APPROVED"));
        item.setReviewedBy(body.get("reviewedBy"));
        item.setReviewedAt(LocalDateTime.now());
        return ResponseEntity.ok(repo.save(item));
    }
}
