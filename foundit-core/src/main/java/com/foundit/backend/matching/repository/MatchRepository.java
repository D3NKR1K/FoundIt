package com.foundit.backend.matching.repository;

import com.foundit.backend.matching.entity.Match;
import com.foundit.backend.matching.entity.MatchStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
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

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT m FROM Match m WHERE m.id = :id")
    Optional<Match> findForUpdateById(@Param("id") UUID id);

    @Query("""
    SELECT m FROM Match m
    WHERE m.status = :status AND m.id <> :excludeId
      AND (m.lostReport.id IN :reportIds OR m.foundReport.id IN :reportIds)
    """)
    List<Match> findCompetingMatches(@Param("status") MatchStatus status,
                                     @Param("excludeId") UUID excludeId,
                                     @Param("reportIds") Collection<UUID> reportIds);
}
