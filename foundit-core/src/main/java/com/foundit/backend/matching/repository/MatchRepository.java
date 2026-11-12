package com.foundit.backend.matching.repository;

import com.foundit.backend.matching.entity.Match;
import com.foundit.backend.matching.entity.MatchStatus;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MatchRepository extends JpaRepository<Match, UUID>, JpaSpecificationExecutor<Match> {
    List<Match> findByStatus(MatchStatus status);

    @Override
    @EntityGraph(attributePaths = {"lostReport", "foundReport"})
    List<Match> findAll(Specification<Match> spec, Sort sort);

    @EntityGraph(attributePaths = {"lostReport", "foundReport"})
    Optional<Match> findWithReportsById(UUID id);
  
    @Query("""
    SELECT COUNT(m) FROM Match m
    WHERE m.lostReport.id = :reportId OR m.foundReport.id = :reportId
    """)
    int countByReportId(@Param("reportId") UUID reportId);
}
