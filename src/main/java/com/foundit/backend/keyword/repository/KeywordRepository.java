package com.foundit.backend.keyword.repository;

import com.foundit.backend.keyword.entity.Keyword;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface KeywordRepository extends JpaRepository<Keyword, UUID> {
    Optional<Keyword> findByName(String name);
}
