package org.daivu.blogsystem.util;

import org.daivu.blogsystem.exception.AppException;
import org.daivu.blogsystem.exception.ErrorCode;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.Map;
import java.util.Set;

public final class PageableUtils {

    private PageableUtils() {
    }

    public static Pageable validate(Pageable pageable, Set<String> allowedFields, Sort defaultSort) {
        Sort sort = pageable.getSort();

        if (sort.isUnsorted()) {
            sort = defaultSort;
        } else {
            for (Sort.Order order : sort) {
                if (!allowedFields.contains(order.getProperty())) {
                    throw new AppException(ErrorCode.INVALID_SORT_FIELD,
                            Map.of("sort", "Allowed sort fields: " + String.join(", ", allowedFields)));
                }
            }
        }

        if (sort.getOrderFor("id") == null) {
            sort = sort.and(Sort.by(Sort.Direction.ASC, "id"));
        }

        return PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), sort);
    }
}
