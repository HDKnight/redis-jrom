package com.dongzili.redis.framework;

import java.lang.annotation.*;

/**
 * redis实体注解
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface RedisEntity {
    /**
     * 键前缀
     */
    String value();
}