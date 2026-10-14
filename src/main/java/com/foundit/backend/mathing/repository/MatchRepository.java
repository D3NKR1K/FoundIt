package com.foundit.backend.mathing.repository;

import com.foundit.backend.mathing.entity.Match;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface MatchRepository extends JpaRepository<Match, UUID> {
}
