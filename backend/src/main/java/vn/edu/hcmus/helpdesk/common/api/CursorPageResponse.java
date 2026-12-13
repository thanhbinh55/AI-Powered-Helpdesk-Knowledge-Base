package vn.edu.hcmus.helpdesk.common.api;

import java.util.List;

public record CursorPageResponse<T>(List<T> data, CursorMetadata page) {
    public record CursorMetadata(int size, boolean hasNext, String nextCursor, Long totalElements) {}

    public static <T> CursorPageResponse<T> of(
            List<T> data, int size, boolean hasNext, String nextCursor, Long totalElements) {
        return new CursorPageResponse<>(data, new CursorMetadata(size, hasNext, nextCursor, totalElements));
    }
}
