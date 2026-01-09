package com.dongzili.redis.framework;

import java.util.List;

/**
 * 分页结果类
 */
public  class Page<T> {
    private List<T> records;
    private long current;
    private long size;
    private long total;

    public Page(List<T> records, long current, long size, long total) {
        this.records = records;
        this.current = current;
        this.size = size;
        this.total = total;
    }

    public long getPages() { return getSize() == 0 ? 0 : (getTotal() + getSize() - 1) / getSize(); }

    public List<T> getRecords() {
        return records;
    }

    public long getCurrent() {
        return current;
    }

    public long getSize() {
        return size;
    }

    public long getTotal() {
        return total;
    }


    public void setRecords(List<T> records) {
        this.records = records;
    }

    public void setCurrent(long current) {
        this.current = current;
    }

    public void setSize(long size) {
        this.size = size;
    }

    public void setTotal(long total) {
        this.total = total;
    }
}