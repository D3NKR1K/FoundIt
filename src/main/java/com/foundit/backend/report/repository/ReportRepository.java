package com.foundit.backend.report.repository;

import com.foundit.backend.report.entity.Report;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface ReportRepository extends JpaRepository<Report, UUID> {
    Page<Report> findByAuthor_Id(UUID authorId, Pageable pageable);
}
