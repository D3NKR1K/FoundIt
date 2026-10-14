package com.foundit.backend.mathing.repository;

import com.foundit.backend.mathing.entity.Match;
import com.foundit.backend.mathing.entity.MatchStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface MatchRepository extends JpaRepository<Match, UUID> {
    List<Match> findByStatus(MatchStatus status);
}
