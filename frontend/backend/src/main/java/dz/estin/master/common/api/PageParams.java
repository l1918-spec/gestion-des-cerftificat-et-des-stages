package dz.estin.master.common.api;

import java.util.Map;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

public final class PageParams {

    public static final int DEFAULT_PAGE_SIZE = 20;
    public static final int MAX_PAGE_SIZE = 100;

    private PageParams() {
    }

    public static Pageable of(Integer page, Integer pageSize, String sort, String order,
                              Map<String, String> sortableFields, String defaultSort) {
        int pageNumber = page == null || page < 1 ? 1 : page;
        int size = pageSize == null || pageSize < 1 ? DEFAULT_PAGE_SIZE : Math.min(pageSize, MAX_PAGE_SIZE);
        String property = sort != null && sortableFields.containsKey(sort)
                ? sortableFields.get(sort)
                : sortableFields.get(defaultSort);
        Sort.Direction direction = "asc".equalsIgnoreCase(order) ? Sort.Direction.ASC : Sort.Direction.DESC;
        return PageRequest.of(pageNumber - 1, size, Sort.by(direction, property));
    }
}
