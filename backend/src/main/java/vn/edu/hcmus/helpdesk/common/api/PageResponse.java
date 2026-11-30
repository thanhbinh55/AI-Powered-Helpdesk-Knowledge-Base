package vn.edu.hcmus.helpdesk.common.api;

import org.springframework.data.domain.Page;

import java.util.List;

public record PageResponse<T>(List<T> data, PageMetadata page) {
    public record PageMetadata(int number, int size, long totalElements, int totalPages) {}

    public static <T> PageResponse<T> of(List<T> data, int number, int size, long totalElements, int totalPages) {
        return new PageResponse<>(data, new PageMetadata(number, size, totalElements, totalPages));
    }

    public static <T> PageResponse<T> from(Page<T> springPage) {
        return new PageResponse<>(
                springPage.getContent(),
                new PageMetadata(
                        springPage.getNumber(),
                        springPage.getSize(),
                        springPage.getTotalElements(),
                        springPage.getTotalPages()
                )
        );
    }
}
