package com.dongzili.redis.framework;

import java.util.List;
import java.util.Map;

/** 元数据类
 *
 */
public class EntityMeta {
    Class<?> entityClass;
    String name;
    String keyName;
    String indexName;
    FieldMeta idField;
    List<FieldMeta> fields;
    Map<String, FieldMeta> fieldMetaMap;

    public Class<?> getEntityClass() {
        return entityClass;
    }

    public void setEntityClass(Class<?> entityClass) {
        this.entityClass = entityClass;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getKeyName() {
        return keyName;
    }

    public void setKeyName(String keyName) {
        this.keyName = keyName;
    }

    public String getIndexName() {
        return indexName;
    }

    public void setIndexName(String indexName) {
        this.indexName = indexName;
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