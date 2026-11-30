package org.daivu.blogsystem.specification;

import org.daivu.blogsystem.dto.request.UserSearchCriteria;
import org.daivu.blogsystem.entity.Role;
import org.daivu.blogsystem.entity.User;
import org.springframework.data.jpa.domain.Specification;

import static org.daivu.blogsystem.specification.SpecificationUtils.LIKE_ESCAPE;
import static org.daivu.blogsystem.specification.SpecificationUtils.containsPattern;
import static org.daivu.blogsystem.specification.SpecificationUtils.hasText;

public final class UserSpecification {

    private UserSpecification() {
    }

    public static Specification<User> withCriteria(UserSearchCriteria criteria) {
        Specification<User> spec = notDeleted();

        if (hasText(criteria.keyword())) {
            spec = spec.and(keywordMatches(criteria.keyword()));
        }
        if (criteria.role() != null) {
            spec = spec.and(hasRole(criteria.role()));
        }
        if (criteria.enabled() != null) {
            spec = spec.and(isEnabled(criteria.enabled()));
        }
        return spec;
    }

    private static Specification<User> notDeleted() {
        return (root, query, cb) -> cb.isNull(root.get("deletedAt"));
    }

    private static Specification<User> keywordMatches(String keyword) {
        return (root, query, cb) -> {
            String pattern = containsPattern(keyword);
            return cb.or(
                    cb.like(cb.lower(root.<String>get("username")), pattern, LIKE_ESCAPE),
                    cb.like(cb.lower(root.<String>get("email")), pattern, LIKE_ESCAPE),
                    cb.like(cb.lower(root.<String>get("fullName")), pattern, LIKE_ESCAPE)
            );
        };
    }

    private static Specification<User> hasRole(Role role) {
        return (root, query, cb) -> cb.equal(root.get("role"), role);
    }

    private static Specification<User> isEnabled(boolean enabled) {
        return (root, query, cb) -> cb.equal(root.get("enabled"), enabled);
    }
}
