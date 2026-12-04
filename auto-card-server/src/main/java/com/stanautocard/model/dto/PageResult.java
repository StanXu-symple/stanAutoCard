package com.stanautocard.model.dto;

import java.util.List;

/**
 * 统一分页结果封装记录类。
 *
 * @param items         当前页数据列表
 * @param page          当前页码（从 0 开始）
 * @param size          每页大小
 * @param totalElements 总记录数
 * @param totalPages    总页数
 * @param <T>           元素泛型
 */
public record PageResult<T>(
        List<T> items,
        int page,
        int size,
        long totalElements,
        int totalPages
) {
}
