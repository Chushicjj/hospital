package com.hospital.util;

import java.io.Serializable;
import java.util.Collections;
import java.util.List;

/**
 * 分页结果对象。
 *
 * <p>由 DAO 计算总数、取出当前页数据后封装，Service 原样返回，
 * JSP 通过 EL 读取 {@code page.list}、{@code page.totalPages} 等属性，
 * 分页控件统一由 {@code pagination.tag} 渲染。
 *
 * @param <T> 列表元素类型
 */
public class PageResult<T> implements Serializable {

    private static final long serialVersionUID = 1L;

    private final int pageNo;
    private final int pageSize;
    private final long total;
    private final List<T> list;

    public PageResult(int pageNo, int pageSize, long total, List<T> list) {
        this.pageSize = pageSize <= 0 ? Constants.DEFAULT_PAGE_SIZE : pageSize;
        this.total = Math.max(total, 0);
        int totalPages = this.total == 0 ? 1 : (int) ((this.total + this.pageSize - 1) / this.pageSize);
        this.pageNo = Math.min(Math.max(pageNo, 1), totalPages);
        this.list = list == null ? Collections.<T>emptyList() : list;
    }

    public static <T> PageResult<T> empty(int pageNo, int pageSize) {
        return new PageResult<T>(pageNo, pageSize, 0, Collections.<T>emptyList());
    }

    public int getPageNo() {
        return pageNo;
    }

    public int getPageSize() {
        return pageSize;
    }

    public long getTotal() {
        return total;
    }

    public List<T> getList() {
        return list;
    }

    /** 总页数，无数据时为 1 页，便于页面显示“第 1/1 页”。 */
    public int getTotalPages() {
        return total == 0 ? 1 : (int) ((total + pageSize - 1) / pageSize);
    }

    /** 当前页第一条记录在结果集中的行号（用于“第 x-y 条”的展示）。 */
    public long getStartRow() {
        return total == 0 ? 0 : (long) (pageNo - 1) * pageSize + 1;
    }

    public long getEndRow() {
        return Math.min((long) pageNo * pageSize, total);
    }

    public boolean isHasPrev() {
        return pageNo > 1;
    }

    public boolean isHasNext() {
        return pageNo < getTotalPages();
    }

    public int getPrevPage() {
        return Math.max(pageNo - 1, 1);
    }

    public int getNextPage() {
        return Math.min(pageNo + 1, getTotalPages());
    }

    public boolean isEmpty() {
        return list.isEmpty();
    }
}
