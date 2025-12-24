package com.appsec.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

/**
 * Generic paginated response wrapper.
 * Returns snake_case JSON to match frontend expectations.
 */
public class PaginatedResponseDTO<T> {
    @JsonProperty("data")
    private List<T> data;
    
    @JsonProperty("total")
    private long total;
    
    @JsonProperty("page")
    private int page;
    
    @JsonProperty("page_size")
    private int pageSize;
    
    @JsonProperty("total_pages")
    private int totalPages;

    public PaginatedResponseDTO() {
    }

    public PaginatedResponseDTO(List<T> data, long total, int page, int pageSize) {
        this.data = data;
        this.total = total;
        this.page = page;
        this.pageSize = pageSize;
        this.totalPages = (int) Math.ceil((double) total / pageSize);
    }

    public List<T> getData() {
        return data;
    }

    public void setData(List<T> data) {
        this.data = data;
    }

    public long getTotal() {
        return total;
    }

    public void setTotal(long total) {
        this.total = total;
    }

    public int getPage() {
        return page;
    }

    public void setPage(int page) {
        this.page = page;
    }

    public int getPageSize() {
        return pageSize;
    }

    public void setPageSize(int pageSize) {
        this.pageSize = pageSize;
        // Recalculate totalPages when pageSize changes
        if (total > 0) {
            this.totalPages = (int) Math.ceil((double) total / pageSize);
        }
    }

    public int getTotalPages() {
        return totalPages;
    }

    public void setTotalPages(int totalPages) {
        this.totalPages = totalPages;
    }
}

