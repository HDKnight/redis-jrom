package com.dongzili.redis.framework;

import java.util.List;
import java.util.Map;

/** 元数据类
 *
 */
public class EntityMeta {
    Class<?> entityClass;
    String prefix;
    String index;
    FieldMeta idField;
    List<FieldMeta> fields;
    Map<String, FieldMeta> fieldMetaMap;

    public Class<?> getEntityClass() {
        return entityClass;
    }

    public void setEntityClass(Class<?> entityClass) {
        this.entityClass = entityClass;
    }

    public String getPrefix() {
        return prefix;
    }

    public void setPrefix(String prefix) {
        this.prefix = prefix;
    }

    public String getIndex() {
        return index;
    }

    public void setIndex(String index) {
        this.index = index;
    }

    public FieldMeta getIdField() {
        return idField;
    }

    public void setIdField(FieldMeta idField) {
        this.idField = idField;
    }

    public List<FieldMeta> getFields() {
        return fields;
    }

    public void setFields(List<FieldMeta> fields) {
        this.fields = fields;
    }

    public Map<String, FieldMeta> getFieldMetaMap() {
        return fieldMetaMap;
    }

    public void setFieldMetaMap(Map<String, FieldMeta> fieldMetaMap) {
        this.fieldMetaMap = fieldMetaMap;
    }
}