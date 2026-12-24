package com.epam.erms.common;

import java.util.List;
import java.util.function.Function;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

public record PageResponse<T>(List<T> content, int page, int size, long totalElements) {
    public static final int MAX_SIZE = 100;

    public static <S, T> PageResponse<T> of(Page<S> source, Function<S, T> mapper) {
        return new PageResponse<>(source.getContent().stream().map(mapper).toList(), source.getNumber(),
                source.getSize(), source.getTotalElements());
    }

    public static PageRequest request(int page, int size) {
        if (page < 0 || size < 1) {
            throw ApiException.badRequest("page must be >= 0 and size >= 1");
        }
        return PageRequest.of(page, Math.min(size, MAX_SIZE), Sort.by("id").ascending());
    }
}
