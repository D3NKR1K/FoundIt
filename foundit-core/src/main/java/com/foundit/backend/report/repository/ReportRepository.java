package com.foundit.backend.report.repository;

import com.foundit.backend.report.entity.Report;
import com.foundit.backend.report.entity.ReportKind;
import com.foundit.backend.report.entity.ReportStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface ReportRepository extends JpaRepository<Report, UUID> {
    Page<Report> findByAuthor_Id(UUID authorId, Pageable pageable);

    @EntityGraph(attributePaths = "keywords")
    @Query(
        """
        SELECT r FROM Report r
        WHERE r.kind = :kind
          AND r.category = :category
          AND r.city = :city
          AND r.status = :status
          AND r.author.id <> :authorId
        """
    )
    List<Report> findMatchCandidates(@Param("kind") ReportKind kind,
                                     @Param("category") String category,
                                     @Param("city") String city,
                                     @Param("status") ReportStatus status,
                                     @Param("authorId") UUID authorId);
}
