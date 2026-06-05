package com.bhagwat.retail.community.controller;

import com.bhagwat.retail.community.entity.SearchKeyWords;
import com.bhagwat.retail.community.service.SearchKeyWordService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/search-keys")
public class SearchKeyController {
    private final SearchKeyWordService searchKeyService;

    @Autowired
    public SearchKeyController(SearchKeyWordService searchKeyService) {
        this.searchKeyService = searchKeyService;
    }

    /**
     * Endpoint to create a new, unique 17-character search key.
     *
     * @param key The search key to create.
     * @return The created SearchKey entity.
     */
    @PostMapping("/create")
    public ResponseEntity<List<SearchKeyWords>> createSearchKey(@RequestParam List<String> keys) {

        try {
            List<SearchKeyWords> newKey = searchKeyService.createSearchKey(keys);
            return ResponseEntity.ok(newKey);
        } catch (RuntimeException e) {
            return new ResponseEntity<>(HttpStatus.CONFLICT); // Key already exists
        }
    }

    /**
     * Endpoint for autocomplete search.
     * Returns keys that start with the input (from Redis) and then
     * keys that contain the input (from the database).
     *
     * @param input The search string (min 3 characters).
     * @return A list of matching search keys.
     */
    @GetMapping("/autocomplete")
    public ResponseEntity<List<String>> autocomplete(@RequestParam String input) {
        if (input.length() < 3) {
            return new ResponseEntity<>(HttpStatus.BAD_REQUEST);
        }
        List<String> results = searchKeyService.autocompleteSearch(input);
        return new ResponseEntity<>(results, HttpStatus.OK);
    }
}
