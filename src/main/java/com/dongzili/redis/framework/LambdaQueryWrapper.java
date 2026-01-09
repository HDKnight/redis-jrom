package com.dongzili.redis.framework;

import java.util.ArrayList;
import java.util.List;

public class LambdaQueryWrapper<T> {

    // Getters for internal use
    private final Class<T> entityClass;
    private final List<Condition> conditions = new ArrayList<>();
    private Integer page;
    private Integer size;
    private String sortField;
    private boolean sortAsc = true;
    
    public LambdaQueryWrapper(Class<T> entityClass) {
        this.entityClass = entityClass;
    }

    /** 等于 */
    public LambdaQueryWrapper<T> eq(LambdaFunction<T, ?> column, Object value) {
        conditions.add(new Condition(column.getFieldName(), Operator.EQ, value));
        return this;
    }

    /** 模糊查询 */
    public LambdaQueryWrapper<T> like(LambdaFunction<T, ?> column, String value) {
        conditions.add(new Condition(column.getFieldName(), Operator.LIKE, value));
        return this;
    }
    /** 大于 */
    public LambdaQueryWrapper<T> gt(LambdaFunction<T, ?> column, Number value) {
        conditions.add(new Condition(column.getFieldName(), Operator.GT, value));
        return this;
    }

    /** 小于 */
    public LambdaQueryWrapper<T> lt(LambdaFunction<T, ?> column, Number value) {
        conditions.add(new Condition(column.getFieldName(), Operator.LT, value));
        return this;
    }

    /** 区间查询 */
    public LambdaQueryWrapper<T> between(LambdaFunction<T, ?> column, Number start, Number end) {
        conditions.add(new Condition(column.getFieldName(), Operator.BETWEEN, new Object[]{start, end}));
        return this;
    }

    /** 分页查询 */
    public LambdaQueryWrapper<T> page(int page, int size) {
        this.page = page;
        this.size = size;
        return this;
    }

    /** 排序ASC */
    public LambdaQueryWrapper<T> orderByAsc(LambdaFunction<T, ?> column) {
        this.sortField = column.getFieldName();
        this.sortAsc = true;
        return this;
    }

    /** 排序DESC */
    public LambdaQueryWrapper<T> orderByDesc(LambdaFunction<T, ?> column) {
        this.sortField = column.getFieldName();
        this.sortAsc = false;
        return this;
    }

    public Class<T> getEntityClass() {
        return this.entityClass;
    }

    public Integer getPage() {
        return this.page;
    }

    public Integer getSize() {
        return this.size;
    }

    public String getSortField() {
        return this.sortField;
    }

    public boolean isSortAsc() {
        return this.sortAsc;
    }

    public Iterable<? extends Condition> getConditions() {
        return this.conditions;
    }


    public void setPage(Integer page) {
        this.page = page;
    }

    public void setSize(Integer size) {
        this.size = size;
    }

    public void setSortField(String sortField) {
        this.sortField = sortField;
    }

    public void setSortAsc(boolean sortAsc) {
        this.sortAsc = sortAsc;
    }
}