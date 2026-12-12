package vn.edu.hcmus.helpdesk.ticket.application;

import java.time.Instant;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import vn.edu.hcmus.helpdesk.common.error.AppException;
import vn.edu.hcmus.helpdesk.common.error.ErrorCode;
import vn.edu.hcmus.helpdesk.ticket.domain.TicketStatus;

public record TicketListQuery(TicketStatus status, String assignedTo, String q,
                              Instant createdFrom, Instant createdBefore, Order sort) {
    public enum Order {
        UPDATED_DESC("updatedAt", Sort.Direction.DESC),
        UPDATED_ASC("updatedAt", Sort.Direction.ASC),
        CREATED_DESC("createdAt", Sort.Direction.DESC),
        CREATED_ASC("createdAt", Sort.Direction.ASC);

        private final String field;
        private final Sort.Direction direction;
        private final Sort ordering;

        Order(String field, Sort.Direction direction) {
            this.field = field;
            this.direction = direction;
            this.ordering = Sort.by(direction, field, "id");
        }

        String field() {
            return field;
        }

        boolean descending() {
            return direction == Sort.Direction.DESC;
        }
    }

    Order effectiveOrder() {
        return sort == null ? Order.UPDATED_DESC : sort;
    }

    void validateCursorParams(int size) {
        if (size < 1 || size > 100) {
            throw AppException.badRequest(ErrorCode.VALIDATION_FAILED, "Trang hoặc kích thước trang không hợp lệ.");
        }
        if (createdFrom != null && createdBefore != null && !createdFrom.isBefore(createdBefore)) {
            throw AppException.badRequest(ErrorCode.VALIDATION_FAILED, "Khoảng ngày tạo không hợp lệ.");
        }
    }

    PageRequest paging(int page, int size) {
        if (page < 0) {
            throw AppException.badRequest(ErrorCode.VALIDATION_FAILED, "Trang hoặc kích thước trang không hợp lệ.");
        }
        validateCursorParams(size);
        return PageRequest.of(page, size, effectiveOrder().ordering);
    }
}
