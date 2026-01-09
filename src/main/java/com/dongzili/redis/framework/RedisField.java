package com.dongzili.redis.framework;

import java.lang.annotation.*;

@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
public @interface RedisField {
    // 是否支持搜索
    boolean searchable() default false;
    // 字段权重
    double weight() default 1.0;
    // 字段类型
    FieldType type() default FieldType.TEXT;
    
    enum FieldType {
        TEXT,
        NUMERIC,
        TAG
    }
}