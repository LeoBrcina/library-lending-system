package hr.algebra.librarylendingsystem.web.api.dto;

import org.springframework.data.domain.Page;

import java.util.List;
import java.util.function.Function;

public record PageResponse<T>(
        List<T> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean first,
        boolean last
) {

    public PageResponse {
        content = List.copyOf(content);
    }

    public static <S, T> PageResponse<T> from(
            Page<S> results,
            Function<? super S, ? extends T> mapper
    ) {
        Page<T> mappedResults = results.map(mapper);

        return new PageResponse<>(
                mappedResults.getContent(),
                mappedResults.getNumber(),
                mappedResults.getSize(),
                mappedResults.getTotalElements(),
                mappedResults.getTotalPages(),
                mappedResults.isFirst(),
                mappedResults.isLast()
        );
    }
}