package com.dongzili.redis.utils;

import com.dongzili.redis.framework.RedisEntity;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.type.filter.AnnotationTypeFilter;
import org.springframework.util.ClassUtils;

import java.lang.annotation.Annotation;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

public class PackageAnnotationScanner {
//    public static Set<Class<?>> scanRedisEntity(String packageName) {
//        ClassPathScanningCandidateComponentProvider scanner =
//            new ClassPathScanningCandidateComponentProvider(false);
//        // 添加注解过滤器
//        scanner.addIncludeFilter(new AnnotationTypeFilter(RedisEntity.class));
//        // 扫描指定包
//        return scanner.findCandidateComponents(packageName).stream()
//                .map(beanDef -> ClassUtils.resolveClassName(Objects.requireNonNull(beanDef.getBeanClassName()), ClassUtils.getDefaultClassLoader()))
//                .collect(Collectors.toSet());
//    }

    public static Set<Class<?>> scanRedisEntity(List<String> packageNames, Class<? extends Annotation> tClass) {
        ClassPathScanningCandidateComponentProvider scanner =
                new ClassPathScanningCandidateComponentProvider(false);
        // 添加注解过滤器
        scanner.addIncludeFilter(new AnnotationTypeFilter(tClass));
        // 扫描指定包
        Set<Class<?>> set = new HashSet<>();
        if (packageNames != null && !packageNames.isEmpty()){
            for (String packageName : packageNames) {
                Set<Class<?>> classes = scanner.findCandidateComponents(packageName).stream()
                        .map(beanDef -> ClassUtils.resolveClassName(Objects.requireNonNull(beanDef.getBeanClassName()), ClassUtils.getDefaultClassLoader()))
                        .collect(Collectors.toSet());
                set.addAll(classes);
            }
        }else{
            Set<Class<?>> classes = scanner.findCandidateComponents("*").stream()
                    .map(beanDef -> ClassUtils.resolveClassName(Objects.requireNonNull(beanDef.getBeanClassName()), ClassUtils.getDefaultClassLoader()))
                    .collect(Collectors.toSet());
            set.addAll(classes);
        }

        return set;

    }
}