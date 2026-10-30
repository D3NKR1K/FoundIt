package com.foundit.backend.mathing.repository;

import com.foundit.backend.mathing.entity.Match;
import com.foundit.backend.mathing.entity.MatchStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface MatchRepository extends JpaRepository<Match, UUID> {
    List<Match> findByStatus(MatchStatus status);

    @Query("""
    SELECT COUNT(m) FROM Match m
    WHERE m.lostReport.id = :reportId OR m.foundReport.id = :reportId
    """)
    int countByReportId(@Param("reportId") UUID reportId);
}
