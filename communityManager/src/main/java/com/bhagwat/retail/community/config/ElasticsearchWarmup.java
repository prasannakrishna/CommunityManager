package com.bhagwat.retail.community.config;

import com.bhagwat.retail.community.service.CommunityDocumentSearchService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class ElasticsearchWarmup {

    private static final Logger log = LoggerFactory.getLogger(ElasticsearchWarmup.class);

    private final CommunityDocumentSearchService searchService;

    public ElasticsearchWarmup(CommunityDocumentSearchService searchService) {
        this.searchService = searchService;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void warmUp() {
        try {
            long start = System.currentTimeMillis();
            searchService.fuzzySearchPrioritizedAndFiltered(List.of("warmup"), null, null);
            log.info("Elasticsearch warmup completed in {}ms", System.currentTimeMillis() - start);
        } catch (Exception e) {
            log.warn("Elasticsearch warmup failed (non-fatal): {}", e.getMessage());
        }
    }
}
