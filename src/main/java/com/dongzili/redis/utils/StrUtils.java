package com.dongzili.redis.utils;

public class StrUtils {

    public static boolean isBlank(String str) {
        return str == null || str.trim().isEmpty();
    }

    public static boolean isNotBlank(String str) {
        return !isBlank(str);
    }

    public static boolean isEmpty(String str) {
        return str == null || str.isEmpty();
    }

    public static boolean isNotEmpty(String str) {
        return !isEmpty(str);
    }

    public static boolean isNull(String str) {
        return str == null;
    }

    public static boolean isNotNull(String str) {
        return !isNull(str);
    }

    public static String getFirstNotBlank(String... strArr) {
        for (String str : strArr) {
            if (isNotBlank(str)) {
                return str;
            }
        }
        return "";
    }
}
