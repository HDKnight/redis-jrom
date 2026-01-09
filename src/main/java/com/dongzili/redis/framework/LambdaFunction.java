package com.dongzili.redis.framework;

import java.io.Serializable;
import java.lang.invoke.SerializedLambda;
import java.lang.reflect.Method;
import java.util.function.Function;

@FunctionalInterface
public interface LambdaFunction<T, R> extends Function<T, R>, Serializable {
    
    default String getFieldName() {
        try {
            Method writeReplace = this.getClass().getDeclaredMethod("writeReplace");
            writeReplace.setAccessible(true);
            SerializedLambda serializedLambda = (SerializedLambda) writeReplace.invoke(this);
            String methodName = serializedLambda.getImplMethodName();
            
            if (methodName.startsWith("get")) {
                return toCamelCase(methodName.substring(3));
            } else if (methodName.startsWith("is")) {
                return toCamelCase(methodName.substring(2));
            }
            return methodName;
        } catch (Exception e) {
            throw new RuntimeException("无法解析Lambda表达式", e);
        }
    }
    
    default String toCamelCase(String str) {
        if (str == null || str.isEmpty()) {
            return str;
        }
        return str.substring(0, 1).toLowerCase() + str.substring(1);
    }
}