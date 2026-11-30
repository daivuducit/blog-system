package org.daivu.blogsystem.dto.request;

import java.time.LocalDate;

public record PostSearchCriteria(
        String keyword,
        String title,
        String author,
        Long authorId,
        LocalDate createdFrom,
        LocalDate createdTo
) {
}
