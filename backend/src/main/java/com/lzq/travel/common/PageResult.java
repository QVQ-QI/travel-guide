package com.lzq.travel.common;

import com.baomidou.mybatisplus.core.metadata.IPage;
import lombok.Data;
import java.util.List;

@Data
public class PageResult<T> {
    private List<T> records;
    private long total;
    private long size;
    private long current;

    public static <T> PageResult<T> of(IPage<T> page) {
        PageResult<T> r = new PageResult<>();
        r.records = page.getRecords();
        r.total = page.getTotal();
        r.size = page.getSize();
        r.current = page.getCurrent();
        return r;
    }

    /** 前置条件注定查不到数据时用，省一次分页查询 */
    public static <T> PageResult<T> empty(long current, long size) {
        PageResult<T> r = new PageResult<>();
        r.records = List.of();
        r.total = 0;
        r.size = size;
        r.current = current;
        return r;
    }
}
