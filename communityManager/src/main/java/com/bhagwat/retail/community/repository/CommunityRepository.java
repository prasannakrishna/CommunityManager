package com.bhagwat.retail.community.repository;

import com.bhagwat.retail.community.entity.Community;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.Set;

@Repository
public interface CommunityRepository extends JpaRepository<Community, Long> {
    List<Community> findByCommunityNameContainingIgnoreCase(String name);
    List<Community> findByLocationAndKeywordsIn(String location, Set<String> keywords);
    Optional<Community> findByCommunityUid(String communityUid);

    @Query("SELECT c FROM Community c JOIN c.keywords k WHERE k IN :keywords GROUP BY c HAVING COUNT(k) = :keywordCount")
    List<Community> findByKeywordsContainingAll(@Param("keywords") Set<String> keywords, @Param("keywordCount") long keywordCount);
}