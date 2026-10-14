package com.foundit.backend.keyword;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface KeywordRepository extends JpaRepository<Keyword, UUID> {
}
