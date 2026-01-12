package com.dongzili.redis.utils;

import com.dongzili.redis.framework.EntityMeta;
import com.dongzili.redis.framework.FieldMeta;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 索引结构缓存管理器
 * 将实体类的索引结构缓存到本地文件，启动时对比是否需要重建索引
 */
public class IndexStructureCache {
    
    private static final Logger log = LoggerFactory.getLogger(IndexStructureCache.class);
    private static final String CACHE_DIR = ".redis-jorm-index-cache";
    private static final Gson gson = new GsonBuilder()
        .registerTypeAdapter(LocalDateTime.class, new LocalDateTimeTimestampTypeAdapter()) // 关键：注册适配器
        .setPrettyPrinting() // 格式化JSON（可选）
        .create();
    private final static Map<String, CachedIndexMeta> cachedMetas = new ConcurrentHashMap<>();
    private final static String cachePath = "." + File.separator + CACHE_DIR;
    
    public IndexStructureCache() {
        // 默认使用用户目录下的缓存文件夹
        init();
    }

    public static void init(){
        initCacheDir();
        loadCache();
    }
//    public IndexStructureCache(String customCachePath) {
//        this.cachePath = customCachePath;
//        initCacheDir();
//        loadCache();
//    }
    
    private static void initCacheDir() {
        try {
            Path path = Paths.get(cachePath);
            if (!Files.exists(path)) {
                Files.createDirectories(path);
                log.debug("创建索引缓存目录: {}", cachePath);
            }
        } catch (IOException e) {
            log.error("创建缓存目录失败: {}", cachePath, e);
        }
    }
    
    private static void loadCache() {
        try {
            File cacheDir = new File(cachePath);
            if (!cacheDir.exists() || !cacheDir.isDirectory()) {
                return;
            }
            
            File[] cacheFiles = cacheDir.listFiles((dir, name) -> name.endsWith(".json"));
            if (cacheFiles == null) {
                return;
            }
            
            for (File file : cacheFiles) {
                try(FileReader fileReader = new FileReader(file)) {
                    CachedIndexMeta meta = gson.fromJson(fileReader, CachedIndexMeta.class);
                    String className = file.getName().replace(".json", "");
                    cachedMetas.put(className, meta);
                    log.debug("加载缓存索引结构: {}", className);
                } catch (IOException e) {
                    log.warn("加载缓存文件失败: {}", file.getName(), e);
                }
            }
            
            log.info("已加载 {} 个索引结构缓存", cachedMetas.size());
        } catch (Exception e) {
            log.error("加载索引缓存失败", e);
        }
    }
    
    /**
     * 检查实体类结构是否变化，需要重建索引
     */
    public static boolean isStructureChanged(EntityMeta entityMeta) {
        String className = entityMeta.getEntityClass().getName();
        CachedIndexMeta cachedMeta = cachedMetas.get(className);
        
        if (cachedMeta == null) {
            // 没有缓存，需要创建索引
            log.info("首次为 {} 创建索引", className);
            cacheStructure(entityMeta);
            return true; // 首次需要创建
        }
        
        // 计算当前实体类的哈希值
        String currentHash = calculateEntityHash(entityMeta);
        
        if (!currentHash.equals(cachedMeta.getHash())) {
            log.info("检测到 {} 结构变化，需要重建索引", className);
            log.debug("旧哈希: {}, 新哈希: {}", cachedMeta.getHash(), currentHash);
            return true;
        }
        
        // 检查字段级别的变化
        if (!isFieldsChanged(cachedMeta, entityMeta)) {
            return false;
        }
        
        log.info("检测到 {} 字段变化，需要重建索引", className);
        return true;
    }
    
    /**
     * 缓存当前实体类的结构
     */
    public static void  cacheStructure(EntityMeta entityMeta) {
        String className = entityMeta.getEntityClass().getName();
        CachedIndexMeta cachedMeta = new CachedIndexMeta();
        cachedMeta.setClassName(className);
        cachedMeta.setHash(calculateEntityHash(entityMeta));
        cachedMeta.setPrefix(entityMeta.getName());
        cachedMeta.setIndex(entityMeta.getKeyName());
        cachedMeta.setFields(new ArrayList<>());
        cachedMeta.setCacheTime(LocalDateTime.now());

        // 记录字段信息
        for (FieldMeta fieldMeta : entityMeta.getFields()) {
            CachedFieldInfo fieldInfo = new CachedFieldInfo();
            fieldInfo.setName(fieldMeta.getName());
            fieldInfo.setType(fieldMeta.getType().toString());
            fieldInfo.setSearchable(fieldMeta.isSearchable());
            fieldInfo.setWeight(fieldMeta.getWeight());
            cachedMeta.getFields().add(fieldInfo);
        }

        // 保存到文件
        File cacheFile = new File(cachePath + File.separator + className + ".json");
//            objectMapper.writeValue(cacheFile, cachedMeta);
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(cacheFile))) {
            // 核心API：toJson(实体对象, 写入流) —— 直接写入，无需先转字符串，更高效
            gson.toJson(cachedMeta, writer);
            log.error("缓存索引结构成功: {}", cacheFile.getAbsolutePath());
        } catch (IOException e) {
            log.error("缓存索引结构失败", e);
        }
        // 更新内存缓存
        cachedMetas.put(className, cachedMeta);
        log.debug("缓存索引结构: {}", className);
    }
    
    /**
     * 清除指定实体类的缓存
     */
    public static void clearCache(Class<?> entityClass) {
        String className = entityClass.getName();
        cachedMetas.remove(className);
        
        File cacheFile = new File(cachePath + File.separator + className + ".json");
        if (cacheFile.exists()) {
            if (cacheFile.delete()) {
                log.debug("清除缓存文件: {}", className);
            }
        }
    }
    
    /**
     * 清除所有缓存
     */
    public static void clearAllCache() {
        cachedMetas.clear();
        File cacheDir = new File(cachePath);
        if (cacheDir.exists() && cacheDir.isDirectory()) {
            File[] files = cacheDir.listFiles((dir, name) -> name.endsWith(".json"));
            if (files != null) {
                for (File file : files) {
                    file.delete();
                }
            }
        }
        log.info("已清除所有索引缓存");
    }
    
    /**
     * 计算实体类结构的哈希值
     */
    private static String calculateEntityHash(EntityMeta entityMeta) {
        try {
            // 构建结构化数据用于哈希计算
            StringBuilder hashBuilder = new StringBuilder();
            hashBuilder.append(entityMeta.getName()).append("|");
            hashBuilder.append(entityMeta.getKeyName()).append("|");
            
            // 按字段名排序，确保顺序一致
            List<FieldMeta> sortedFields = new ArrayList<>(entityMeta.getFields());
            sortedFields.sort(Comparator.comparing(FieldMeta::getName));
            
            for (FieldMeta field : sortedFields) {
                hashBuilder.append(field.getName()).append(":");
                hashBuilder.append(field.getType()).append(":");
                hashBuilder.append(field.isSearchable()).append(":");
                hashBuilder.append(field.getWeight()).append(";");
            }
            
            String hashString = hashBuilder.toString();
            return Integer.toHexString(hashString.hashCode());
        } catch (Exception e) {
            log.error("计算实体哈希失败", e);
            return UUID.randomUUID().toString().substring(0, 8); // 失败时使用随机值
        }
    }
    
    /**
     * 检查字段级别的变化
     */
    private static boolean isFieldsChanged(CachedIndexMeta cachedMeta, EntityMeta entityMeta) {
        if (cachedMeta.getFields().size() != entityMeta.getFields().size()) {
            return true; // 字段数量变化
        }
        
        Map<String, CachedFieldInfo> cachedFieldMap = new HashMap<>();
        for (CachedFieldInfo field : cachedMeta.getFields()) {
            cachedFieldMap.put(field.getName(), field);
        }
        
        for (FieldMeta field : entityMeta.getFields()) {
            CachedFieldInfo cachedField = cachedFieldMap.get(field.getName());
            if (cachedField == null) {
                return true; // 新增字段
            }
            
            // 检查字段属性是否变化
            if (!cachedField.getType().equals(field.getType().toString()) ||
                cachedField.isSearchable() != field.isSearchable() ||
                Math.abs(cachedField.getWeight() - field.getWeight()) > 0.001) {
                return true; // 字段属性变化
            }
        }
        
        return false;
    }
    
    // 缓存数据结构类
    public static class CachedIndexMeta {
        private String className;
        private String hash;
        private String prefix;
        private String index;
        private List<CachedFieldInfo> fields;
        private LocalDateTime cacheTime;
        
        // getters and setters
        public String getClassName() { return className; }
        public void setClassName(String className) { this.className = className; }
        
        public String getHash() { return hash; }
        public void setHash(String hash) { this.hash = hash; }
        
        public String getPrefix() { return prefix; }
        public void setPrefix(String prefix) { this.prefix = prefix; }
        
        public String getIndex() { return index; }
        public void setIndex(String index) { this.index = index; }
        
        public List<CachedFieldInfo> getFields() { return fields; }
        public void setFields(List<CachedFieldInfo> fields) { this.fields = fields; }
        
        public LocalDateTime getCacheTime() { return cacheTime; }
        public void setCacheTime(LocalDateTime cacheTime) { this.cacheTime = cacheTime; }
    }
    
    public static class CachedFieldInfo {
        private String name;
        private String type; // TEXT, NUMERIC, TAG
        private boolean searchable;
        private double weight;
        
        // getters and setters
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        
        public String getType() { return type; }
        public void setType(String type) { this.type = type; }
        
        public boolean isSearchable() { return searchable; }
        public void setSearchable(boolean searchable) { this.searchable = searchable; }
        
        public double getWeight() { return weight; }
        public void setWeight(double weight) { this.weight = weight; }
    }
}