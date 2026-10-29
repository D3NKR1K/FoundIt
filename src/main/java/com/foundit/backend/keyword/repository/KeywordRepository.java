package com.foundit.backend.keyword.repository;

import com.foundit.backend.keyword.entity.Keyword;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface KeywordRepository extends JpaRepository<Keyword, UUID> {
    Optional<Keyword> findByName(String name);
    List<Keyword> findAllByOrderByNameAsc();
    boolean existsByName(String name);

    @Query("select count(r) > 0 from Report r join r.keywords k where k.id = :keywordId")
    boolean isUsed(@Param("keywordId") UUID keywordId);
}
