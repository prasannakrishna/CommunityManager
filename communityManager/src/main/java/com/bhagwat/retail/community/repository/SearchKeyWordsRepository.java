package com.bhagwat.retail.community.repository;

import com.bhagwat.retail.community.entity.SearchKeyWords;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SearchKeyWordsRepository extends JpaRepository<SearchKeyWords, String> {

    /**
     * Finds a search key by its exact string value.
     * Used to check for key existence before creation.
     *
     * @param searchKey The 17-character key to find.
     * @return An Optional containing the SearchKey if found.
     */
    Optional<SearchKeyWords> findBySearchKey(String searchKey);

    /**
     * Finds all search keys that contain a given substring.
     * This is used for the "contains" autocomplete logic.
     * The database will use an index to optimize this query.
     *
     * @param keyword The substring to search for.
     * @return A list of SearchKey entities.
     */
    List<SearchKeyWords> findBySearchKeyContaining(String keyword);
}