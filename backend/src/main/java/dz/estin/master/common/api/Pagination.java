package dz.estin.master.common.api;

import org.springframework.data.domain.Page;

public record Pagination(int page, int pageSize, long total, int totalPages) {

    public static Pagination of(Page<?> page) {
        return new Pagination(page.getNumber() + 1, page.getSize(), page.getTotalElements(), page.getTotalPages());
    }
}
