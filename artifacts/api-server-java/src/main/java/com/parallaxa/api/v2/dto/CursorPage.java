package com.parallaxa.api.v2.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Cursor-based pagination result for v2 API.
 * More scalable than offset-based pagination for large datasets.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL)
public class CursorPage<T> {

    private List<T> items;
    private String nextCursor;
    private int size;
    private boolean hasNext;
    private long totalElements;

    public static <T> CursorPage<T> of(List<T> items, String nextCursor, int size, boolean hasNext, long totalElements) {
        return CursorPage.<T>builder()
                .items(items)
                .nextCursor(nextCursor)
                .size(size)
                .hasNext(hasNext)
                .totalElements(totalElements)
                .build();
    }
}
