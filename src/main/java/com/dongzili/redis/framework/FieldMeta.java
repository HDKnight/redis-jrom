package com.dongzili.redis.framework;

import java.lang.reflect.Field;

/**
 * 字段元数据
 */
public class FieldMeta {
    String name;
    Field field;
    boolean searchable;
    double weight;
    RedisField.FieldType type;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Field getField() {
        return field;
    }

    public void setField(Field field) {
        this.field = field;
    }

    public boolean isSearchable() {
        return searchable;
    }

    public void setSearchable(boolean searchable) {
        this.searchable = searchable;
    }

    public double getWeight() {
        return weight;
    }

    public void setWeight(double weight) {
        this.weight = weight;
    }

    public RedisField.FieldType getType() {
        return type;
    }

    public void setType(RedisField.FieldType type) {
        this.type = type;
    }
}