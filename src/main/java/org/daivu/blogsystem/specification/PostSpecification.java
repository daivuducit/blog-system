package org.daivu.blogsystem.specification;

import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import org.daivu.blogsystem.dto.request.PostSearchCriteria;
import org.daivu.blogsystem.entity.Post;
import org.daivu.blogsystem.entity.User;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.daivu.blogsystem.specification.SpecificationUtils.LIKE_ESCAPE;
import static org.daivu.blogsystem.specification.SpecificationUtils.containsPattern;
import static org.daivu.blogsystem.specification.SpecificationUtils.hasText;

public final class PostSpecification {

    private PostSpecification() {
    }

    public static Specification<Post> withCriteria(PostSearchCriteria criteria) {
        Specification<Post> spec = authorNotDeleted();

        if (hasText(criteria.keyword())) {
            spec = spec.and(keywordMatches(criteria.keyword()));
        }
        if (hasText(criteria.title())) {
            spec = spec.and(titleContains(criteria.title()));
        }
        if (hasText(criteria.author())) {
            spec = spec.and(authorContains(criteria.author()));
        }
        if (criteria.authorId() != null) {
            spec = spec.and(hasAuthorId(criteria.authorId()));
        }
        if (criteria.createdFrom() != null) {
            spec = spec.and(createdFrom(criteria.createdFrom()));
        }
        if (criteria.createdTo() != null) {
            spec = spec.and(createdTo(criteria.createdTo()));
        }
        return spec;
    }

    private static Specification<Post> authorNotDeleted() {
        return (root, query, cb) -> cb.isNull(root.get("author").get("deletedAt"));
    }

    private static Specification<Post> keywordMatches(String keyword) {
        return (root, query, cb) -> {
            String pattern = containsPattern(keyword);
            Join<Post, User> author = root.join("author", JoinType.INNER);
            return cb.or(
                    cb.like(cb.lower(root.<String>get("title")), pattern, LIKE_ESCAPE),
                    cb.like(cb.lower(author.<String>get("username")), pattern, LIKE_ESCAPE),
                    cb.like(cb.lower(author.<String>get("fullName")), pattern, LIKE_ESCAPE)
            );
        };
    }

    private static Specification<Post> titleContains(String title) {
        return (root, query, cb) ->
                cb.like(cb.lower(root.<String>get("title")), containsPattern(title), LIKE_ESCAPE);
    }

    private static Specification<Post> authorContains(String author) {
        return (root, query, cb) -> {
            String pattern = containsPattern(author);
            Join<Post, User> authorJoin = root.join("author", JoinType.INNER);
            return cb.or(
                    cb.like(cb.lower(authorJoin.<String>get("username")), pattern, LIKE_ESCAPE),
                    cb.like(cb.lower(authorJoin.<String>get("fullName")), pattern, LIKE_ESCAPE)
            );
        };
    }

    private static Specification<Post> hasAuthorId(Long authorId) {
        return (root, query, cb) -> cb.equal(root.get("author").get("id"), authorId);
    }

    private static Specification<Post> createdFrom(LocalDate from) {
        LocalDateTime start = from.atStartOfDay();
        return (root, query, cb) -> cb.greaterThanOrEqualTo(root.<LocalDateTime>get("createdAt"), start);
    }

    private static Specification<Post> createdTo(LocalDate to) {
        LocalDateTime endExclusive = to.plusDays(1).atStartOfDay();
        return (root, query, cb) -> cb.lessThan(root.<LocalDateTime>get("createdAt"), endExclusive);
    }
}
