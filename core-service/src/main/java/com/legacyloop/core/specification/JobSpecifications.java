package com.legacyloop.core.specification;

import com.legacyloop.common.enums.JobStatus;
import com.legacyloop.core.entity.Job;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Criteria API filters behind GET /api/v1/jobs (SRS REQ-3.2). Composed rather than written
 * as one giant JPQL string, so adding a filter never touches the existing ones.
 */
public final class JobSpecifications {

    private JobSpecifications() {
    }

    public static Specification<Job> withFilters(String keyword, String skills, String location,
                                                 String employmentType, Long companyId,
                                                 BigDecimal minSalary, JobStatus status) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (StringUtils.hasText(keyword)) {
                String like = "%" + keyword.trim().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("title")), like),
                        cb.like(cb.lower(root.get("description")), like),
                        cb.like(cb.lower(root.get("company").get("name")), like)));
            }
            if (StringUtils.hasText(skills)) {
                // "Java,React" -> a job matching ANY of the tags
                List<Predicate> skillPredicates = new ArrayList<>();
                for (String skill : skills.split(",")) {
                    if (StringUtils.hasText(skill)) {
                        skillPredicates.add(cb.like(cb.lower(root.get("requiredSkills")),
                                "%" + skill.trim().toLowerCase() + "%"));
                    }
                }
                if (!skillPredicates.isEmpty()) {
                    predicates.add(cb.or(skillPredicates.toArray(new Predicate[0])));
                }
            }
            if (StringUtils.hasText(location)) {
                predicates.add(cb.like(cb.lower(root.get("location")),
                        "%" + location.trim().toLowerCase() + "%"));
            }
            if (StringUtils.hasText(employmentType)) {
                predicates.add(cb.equal(cb.lower(root.get("employmentType")),
                        employmentType.trim().toLowerCase()));
            }
            if (companyId != null) {
                predicates.add(cb.equal(root.get("company").get("id"), companyId));
            }
            if (minSalary != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("salaryMax"), minSalary));
            }
            predicates.add(cb.equal(root.get("status"), status == null ? JobStatus.OPEN : status));

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
