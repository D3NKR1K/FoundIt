package com.foundit.backend.mathing.specification;

import com.foundit.backend.mathing.entity.Match;
import com.foundit.backend.mathing.entity.MatchStatus;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

public final class MatchSpecifications {

    private MatchSpecifications() {
    }

    public static Specification<Match> withFilters(
            MatchStatus status,
            Integer minScore,
            String category
    ) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (status != null) {
                predicates.add(
                        cb.equal(root.get("status"), status)
                );
            }

            if (minScore != null) {
                predicates.add(
                        cb.greaterThanOrEqualTo(root.<Integer>get("score"), minScore)
                );
            }

            if (category != null && !category.isBlank()) {
                predicates.add(
                        cb.equal(
                                root.join("lostReport").get("category"),
                                category.trim()
                        )
                );
            }

            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }
}
