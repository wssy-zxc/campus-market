package com.campus.market.common;

import lombok.Data;

import java.util.List;

@Data
public class PageResult<T> {
    private List<T> list;
    private long total;
    private int page;
    private int size;
    private int totalPages;

    public static <T> PageResult<T> of(List<T> list, long total, int page, int size) {
        PageResult<T> pr = new PageResult<>();
        pr.setList(list);
        pr.setTotal(total);
        pr.setPage(page);
        pr.setSize(size);
        pr.setTotalPages((int) Math.ceil((double) total / size));
        return pr;
    }
}
