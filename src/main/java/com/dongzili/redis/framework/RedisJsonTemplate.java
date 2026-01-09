package com.dongzili.redis.framework;

import com.dongzili.redis.utils.IndexStructureCache;
import com.dongzili.redis.utils.StrUtils;
import com.google.gson.Gson;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import redis.clients.jedis.JedisPooled;
import redis.clients.jedis.json.Path2;
import redis.clients.jedis.search.*;
import redis.clients.jedis.search.schemafields.NumericField;
import redis.clients.jedis.search.schemafields.SchemaField;
import redis.clients.jedis.search.schemafields.TagField;
import redis.clients.jedis.search.schemafields.TextField;

import java.lang.reflect.Field;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.stream.Collectors;

public class RedisJsonTemplate {
    
    private static final Logger log = LoggerFactory.getLogger(RedisJsonTemplate.class);
    private final JedisPooled client;
    private final Map<Class<?>, EntityMeta> metaCache = new ConcurrentHashMap<>();
    private final Gson gson = new Gson();
    private final IndexStructureCache structureCache;
    private boolean autoCreateIndex = true; // 自动创建索引开关

    public RedisJsonTemplate(JedisPooled client) {
        this.client = client;
        this.structureCache = new IndexStructureCache();
    }
    public RedisJsonTemplate(JedisPooled client, String cachePath) {
        this.client = client;
        this.structureCache = new IndexStructureCache(cachePath);
    }

    public RedisJsonTemplate(JedisPooled client, boolean autoCreateIndex) {
        this.client = client;
        this.structureCache = new IndexStructureCache();
        this.autoCreateIndex = autoCreateIndex;
    }
    public void setAutoCreateIndex(boolean autoCreateIndex) {
        this.autoCreateIndex = autoCreateIndex;
    }
    
    // 保存或更新
    public <T> boolean save(T entity) {
        EntityMeta meta = getEntityMeta(entity.getClass());

        try {
            String id = getIdValue(entity);
            String key = meta.getPrefix() + id;
            client.jsonSet(key, Path2.ROOT_PATH, gson.toJson(entity));

            // 自动创建索引（如果需要）
            if (autoCreateIndex) {
                ensureIndexExists(meta);
            }
            
            return true;
        } catch (Exception e) {
            log.error("保存实体失败", e);
            return false;
        }
    }
    
    // 批量保存
    public <T> boolean saveBatch(Collection<T> entityList) {
        if (entityList == null || entityList.isEmpty()) {
            return true;
        }
        
        for (T entity : entityList) {
            if (!save(entity)) {
                return false;
            }
        }
        return true;
    }
    
    // 根据ID删除
    public <T> boolean deleteById(Class<T> entityClass, Object id) {
        EntityMeta meta = getEntityMeta(entityClass);
        String key = meta.getPrefix() + id;
        return client.del(key) > 0;
    }
    
    // 根据ID查询
//    public <T> T selectById(Class<T> entityClass, Object id) {
//        EntityMeta meta = getEntityMeta(entityClass);
//        String key = meta.getPrefix() + id;
//        try {
//            Object json = client.jsonGet(key);
//            if (json == null) {
//                return null;
//            }
//            return JSONUtil.toBean(json.toString(), entityClass);
//        } catch (Exception e) {
//            log.error("根据ID查询失败 key={}", key, e);
//            return null;
//        }
//    }
    public <T> T selectById(Class<T> entityClass, Object id) {
        EntityMeta meta = getEntityMeta(entityClass);
        String key = meta.getPrefix() + id;
        try {
            Object json = client.jsonGet(key);
            if (json == null) {
                return null;
            }
            // 处理不同的返回类型
            if (json instanceof String) {
                return gson.fromJson((String) json, entityClass); //JSONUtil.toBean((String) json, entityClass);
            } else if (json instanceof org.json.JSONObject) {
                return gson.fromJson(json.toString(), entityClass);
            } else {
                return gson.fromJson(gson.toJson(json), entityClass);
            }
        } catch (Exception e) {
            log.error("根据ID查询失败 key={}", key, e);
            return null;
        }
    }
    
    // Lambda查询列表
    public <T> List<T> selectList(Class<T> entityClass, Consumer<LambdaQueryWrapper<T>> consumer) {
        LambdaQueryWrapper<T> wrapper = new LambdaQueryWrapper<>(entityClass);
        consumer.accept(wrapper);
        return selectList(wrapper);
    }
    
    public <T> List<T> selectList(LambdaQueryWrapper<T> wrapper) {
        EntityMeta meta = getEntityMeta(wrapper.getEntityClass());
        
        try {
            // 构建查询条件
            String queryString = buildQueryString(wrapper, meta);
            if (queryString.trim().isEmpty()) {
                queryString = "*";
            }
            
            Query query = new Query(queryString);
            
            // 分页处理
            Integer page = wrapper.getPage();
            Integer size = wrapper.getSize();
            if (page != null && size != null) {
                query.limit((page - 1) * size, size);
            }
            
            // 排序处理
            if (wrapper.getSortField() != null) {
                query.setSortBy(wrapper.getSortField(), wrapper.isSortAsc());
            }
            
            log.debug("执行搜索查询: index={}, query={}", meta.getIndex(), queryString);
            
            SearchResult result = client.ftSearch(meta.getIndex(), query);
            
            List<T> list = new ArrayList<>();
            for (Document doc : result.getDocuments()) {
                try {
                    String id = doc.getId();
                    if (id != null && id.startsWith(meta.getPrefix())) {
                        id = id.substring(meta.getPrefix().length());
                    }
                    // 通过ID重新获取完整对象
                    T entity = selectById(wrapper.getEntityClass(), id);
                    if (entity != null) {
                        list.add(entity);
                    }
                } catch (Exception e) {
                    log.error("处理文档失败: {}", doc, e);
                }
            }
            return list;
        } catch (Exception e) {
            log.error("查询失败", e);
            return Collections.emptyList();
        }
    }
    
    // 构建查询字符串
    private <T> String buildQueryString(LambdaQueryWrapper<T> wrapper, EntityMeta meta) {
        StringBuilder queryBuilder = new StringBuilder();
        
        for (Condition condition : wrapper.getConditions()) {
            if (queryBuilder.length() > 0) {
                queryBuilder.append(" ");
            }
            
            // 获取字段的索引名（使用字段名作为索引别名）
            String fieldName = condition.getField();
            FieldMeta fieldMeta = meta.getFieldMetaMap().get(fieldName);
            
            if (fieldMeta == null) {
                log.warn("字段 {} 未建立索引，跳过查询条件", fieldName);
                continue;
            }
            
            // 使用字段名作为索引字段名

            switch (condition.getOperator()) {
                case EQ:
                    if (fieldMeta.getType() == RedisField.FieldType.NUMERIC) {
                        // 数字字段的等值查询
                        queryBuilder.append("@").append(fieldName)
                                   .append(":[").append(condition.getValue()).append(" ").append(condition.getValue()).append("]");
                    } else if (fieldMeta.getType() == RedisField.FieldType.TAG) {
                        // TAG字段查询 - 注意转义特殊字符
                        String tagValue = escapeTagValue(condition.getValue().toString());
                        queryBuilder.append("@").append(fieldName).append(":{").append(tagValue).append("}");
                    } else {
                        // TEXT字段
                        queryBuilder.append("@").append(fieldName).append(":").append(condition.getValue());
                    }
                    break;
                case LIKE:
                    if (fieldMeta.getType() == RedisField.FieldType.TEXT) {
                        queryBuilder.append("@").append(fieldName).append(":*").append(condition.getValue()).append("*");
                    } else {
                        // 非TEXT字段不支持LIKE查询
                        log.warn("字段 {} 不是TEXT类型，不支持LIKE查询", fieldName);
                    }
                    break;
                case GT:
                    if (fieldMeta.getType() == RedisField.FieldType.NUMERIC) {
                        queryBuilder.append("@").append(fieldName).append(":[(").append(condition.getValue()).append(" inf]");
                    } else {
                        log.warn("字段 {} 不是NUMERIC类型，不支持GT查询", fieldName);
                    }
                    break;
                case LT:
                    if (fieldMeta.getType() == RedisField.FieldType.NUMERIC) {
                        queryBuilder.append("@").append(fieldName).append(":[-inf (").append(condition.getValue()).append("]");
                    } else {
                        log.warn("字段 {} 不是NUMERIC类型，不支持LT查询", fieldName);
                    }
                    break;
                case BETWEEN:
                    if (fieldMeta.getType() == RedisField.FieldType.NUMERIC) {
                        Object[] range = (Object[]) condition.getValue();
                        queryBuilder.append("@").append(fieldName).append(":[")
                                .append(range[0]).append(" ").append(range[1]).append("]");
                    } else {
                        log.warn("字段 {} 不是NUMERIC类型，不支持BETWEEN查询", fieldName);
                    }
                    break;
            }
        }
        
        return queryBuilder.toString();
    }
    
    // 转义TAG值中的特殊字符
    private String escapeTagValue(String value) {
        // TAG值中不能包含逗号、空格等特殊字符
        return value.replace(",", "\\,").replace(" ", "\\ ");
    }
    
    // 分页查询
    public <T> Page<T> selectPage(Class<T> entityClass, int page, int size, 
                                   Consumer<LambdaQueryWrapper<T>> consumer) {
        LambdaQueryWrapper<T> wrapper = new LambdaQueryWrapper<>(entityClass);
        consumer.accept(wrapper);
        return selectPage(wrapper, page, size);
    }
    
    public <T> Page<T> selectPage(LambdaQueryWrapper<T> wrapper, int page, int size) {
        wrapper.page(page, size);
        
        // 获取总数
        long total = getTotalCount(wrapper);
        
        // 获取分页数据
        List<T> records = selectList(wrapper);
        
        return new Page<>(records, page, size, total);
    }
    
    private <T> long getTotalCount(LambdaQueryWrapper<T> wrapper) {
        EntityMeta meta = getEntityMeta(wrapper.getEntityClass());
        
        try {
            String queryString = buildQueryString(wrapper, meta);
            if (queryString.trim().isEmpty()) {
                queryString = "*";
            }
            
            Query query = new Query(queryString);
            query.limit(0, 0); // 只返回总数，不返回文档
            
            SearchResult result = client.ftSearch(meta.getIndex(), query);
            return result.getTotalResults();
        } catch (Exception e) {
            log.error("获取总数失败", e);
            return 0;
        }
    }
    
    // 更新操作
    public <T> boolean updateById(T entity) {
        return save(entity);
    }
    
    // 存在性判断
    public <T> boolean exists(Class<T> entityClass, LambdaFunction<T, ?> column, Object value) {
        LambdaQueryWrapper<T> wrapper = new LambdaQueryWrapper<>(entityClass);
        wrapper.eq(column, value);
        List<T> list = selectList(wrapper);
        return !list.isEmpty();
    }
    
    // 模糊搜索
    public <T> List<T> searchLike(Class<T> entityClass, LambdaFunction<T, ?> column, String keyword) {
        LambdaQueryWrapper<T> wrapper = new LambdaQueryWrapper<>(entityClass);
        wrapper.like(column, keyword);
        return selectList(wrapper);
    }
    
    // 私有方法
    private <T> EntityMeta getEntityMeta(Class<T> entityClass) {
        return metaCache.computeIfAbsent(entityClass, clazz -> {
            RedisEntity entityAnn = clazz.getAnnotation(RedisEntity.class);
            String prefix = "json:";
            String index = clazz.getSimpleName().toLowerCase() + "-idx";
            
            if (entityAnn != null) {
                if (StrUtils.isNotBlank(entityAnn.value())) {
                    prefix = "jorm:"+entityAnn.value()+":";
                }
                if (StrUtils.isNotBlank(entityAnn.value())) {
                    index = "jorm:"+entityAnn.value()+"-idx";
                }
            }
            
            EntityMeta meta = new EntityMeta();
            meta.setEntityClass(clazz);
            meta.setPrefix(prefix.endsWith(":") ? prefix : prefix + ":");
            meta.setIndex(index);
            meta.setFieldMetaMap(new HashMap<>());
            
            // 收集字段信息
            List<FieldMeta> fields = new ArrayList<>();
            for (Field field : clazz.getDeclaredFields()) {
                field.setAccessible(true);
                
                FieldMeta fieldMeta = new FieldMeta();
                fieldMeta.setName(field.getName());
                fieldMeta.setField(field);
                
                if (field.isAnnotationPresent(RedisId.class)) {
                    meta.setIdField(fieldMeta);
                }
                
                RedisField fieldAnn = field.getAnnotation(RedisField.class);
                if (fieldAnn != null) {
                    fieldMeta.setSearchable(fieldAnn.searchable());
                    fieldMeta.setWeight(fieldAnn.weight());
                    fieldMeta.setType(fieldAnn.type());
                } else {
                    // 默认不搜索
                    fieldMeta.setSearchable(false);
                    fieldMeta.setType(RedisField.FieldType.TEXT);
                }
                
                fields.add(fieldMeta);
                meta.getFieldMetaMap().put(fieldMeta.getName(), fieldMeta);
            }
            meta.setFields(fields);
            
            return meta;
        });
    }
    
    private <T> String getIdValue(T entity) throws IllegalAccessException {
        EntityMeta meta = getEntityMeta(entity.getClass());
        if (meta.getIdField() == null) {
            throw new RuntimeException("实体类必须有一个@RedisId字段");
        }
        
        Object value = meta.getIdField().getField().get(entity);
        if (value == null) {
            throw new RuntimeException("ID值不能为空");
        }
        
        return value.toString();
    }
    
//    private void ensureIndexExists(EntityMeta meta) {
//        try {
//            // 检查索引是否存在
//            try {
//                Map<String, Object> info = client.ftInfo(meta.getIndex());
//                log.debug("索引已存在: {}", meta.getIndex());
//                return; // 索引已存在
//            } catch (Exception e) {
//                // 索引不存在，创建它
//                log.debug("创建索引: {}", meta.getIndex());
//            }
//
//            List<SchemaField> schemaFields = new ArrayList<>();
//            for (FieldMeta fieldMeta : meta.getFields()) {
//                if (fieldMeta.isSearchable()) {
//                    String jsonPath = "$." + fieldMeta.getName();
//                    SchemaField schemaField;
//
//                    switch (fieldMeta.getType()) {
//                        case NUMERIC:
//                            // 数字字段，使用字段名作为别名
//                            schemaField = NumericField.of(jsonPath).as(fieldMeta.getName());
//                            break;
//                        case TAG:
//                            // TAG字段，使用字段名作为别名
//                            schemaField = TagField.of(jsonPath).as(fieldMeta.getName());
//                            break;
//                        case TEXT:
//                        default:
//                            // TEXT字段，使用字段名作为别名
//                            schemaField = TextField.of(jsonPath).as(fieldMeta.getName()).weight(fieldMeta.getWeight());
//                            break;
//                    }
//
//                    schemaFields.add(schemaField);
//                    log.debug("添加索引字段: {} -> {} (路径: {})", fieldMeta.getName(), fieldMeta.getType(), jsonPath);
//                }
//            }
//
//            if (!schemaFields.isEmpty()) {
//                FTCreateParams params = FTCreateParams.createParams()
//                        .on(IndexDataType.JSON)
//                        .addPrefix(meta.getPrefix());
//
//                client.ftCreate(meta.getIndex(), params,
//                        schemaFields.toArray(new SchemaField[0]));
//                log.info("创建索引成功: {}, 字段数: {}", meta.getIndex(), schemaFields.size());
//            } else {
//                log.warn("没有可搜索的字段，跳过索引创建");
//            }
//        } catch (Exception e) {
//            if (e.getMessage().contains("Index already exists")) {
//                log.debug("索引已存在: {}", meta.getIndex());
//            } else {
//                log.error("索引创建失败: {}", e.getMessage(), e);
//                throw new RuntimeException("创建索引失败: " + e.getMessage(), e);
//            }
//        }
//    }
    
    // 获取索引信息
    public Map<String, Object> getIndexInfo(Class<?> entityClass) {
        EntityMeta meta = getEntityMeta(entityClass);
        try {
            return client.ftInfo(meta.getIndex());
        } catch (Exception e) {
            log.error("获取索引信息失败", e);
            return null;
        }
    }
    
    // 删除索引
    public void dropIndex(Class<?> entityClass) {
        EntityMeta meta = getEntityMeta(entityClass);
        try {
            client.ftDropIndex(meta.getIndex());
            log.info("删除索引: {}", meta.getIndex());
        } catch (Exception e) {
            log.warn("删除索引失败: {}", e.getMessage());
        }
    }





    /**
     * 初始化所有已注册实体类的索引
     * 应该在应用启动时调用
     */
    public void initAllIndexes() {
        if (!autoCreateIndex) {
            log.info("自动创建索引已关闭，跳过索引初始化");
            return;
        }

        log.info("开始初始化索引...");
        int created = 0;
        int skipped = 0;
        int failed = 0;

        for (EntityMeta meta : metaCache.values()) {
            try {
                boolean createdNow = ensureIndexExists(meta);
                if (createdNow) {
                    created++;
                } else {
                    skipped++;
                }
            } catch (Exception e) {
                log.error("初始化索引失败: {}", meta.getEntityClass().getName(), e);
                failed++;
            }
        }

        log.info("索引初始化完成 - 新建: {}, 跳过: {}, 失败: {}", created, skipped, failed);
    }

    /**
     * 注册实体类并初始化索引
     */
    public <T> void registerEntity(Class<T> entityClass) {
        // 获取元数据（这会触发元数据缓存）
        EntityMeta meta = getEntityMeta(entityClass);

        // 初始化索引（如果需要）
        if (autoCreateIndex) {
            ensureIndexExists(meta);
        }
    }

    // 确保索引存在（有变化时重建）
    private boolean ensureIndexExists(EntityMeta meta) {
        try {
            // 检查索引是否存在
            boolean indexExists = false;
            try {
                client.ftInfo(meta.getIndex());
                indexExists = true;
                log.debug("索引已存在: {}", meta.getIndex());
            } catch (Exception e) {
                log.debug("索引不存在: {}", meta.getIndex());
            }

            // 检查结构是否变化
            boolean structureChanged = structureCache.isStructureChanged(meta);

            if (indexExists) {
                if (structureChanged) {
                    // 结构变化，重建索引
                    log.info("检测到结构变化，重建索引: {}", meta.getIndex());
                    client.ftDropIndex(meta.getIndex());
                    createIndex(meta);
                    structureCache.cacheStructure(meta);
                    return true;
                }
                return false; // 索引已存在且无变化
            } else {
                // 索引不存在，创建新索引
                log.info("创建新索引: {}", meta.getIndex());
                createIndex(meta);
                structureCache.cacheStructure(meta);
                return true;
            }
        } catch (Exception e) {
            log.error("处理索引失败: {}", e.getMessage(), e);
            throw new RuntimeException("处理索引失败: " + e.getMessage(), e);
        }
    }

    // 创建索引
    private void createIndex(EntityMeta meta) {
        List<SchemaField> schemaFields = new ArrayList<>();
        int searchableCount = 0;

        for (FieldMeta fieldMeta : meta.getFields()) {
            if (fieldMeta.isSearchable()) {
                String jsonPath = "$." + fieldMeta.getName();
                SchemaField schemaField;

                switch (fieldMeta.getType()) {
                    case NUMERIC:
                        schemaField = NumericField.of(jsonPath).as(fieldMeta.getName());
                        break;
                    case TAG:
                        schemaField = TagField.of(jsonPath).as(fieldMeta.getName());
                        break;
                    case TEXT:
                    default:
                        schemaField = TextField.of(jsonPath).as(fieldMeta.getName()).weight(fieldMeta.getWeight());
                        break;
                }

                schemaFields.add(schemaField);
                searchableCount++;
                log.debug("添加索引字段: {} -> {} (路径: {})", fieldMeta.getName(), fieldMeta.getType(), jsonPath);
            }
        }

        if (!schemaFields.isEmpty()) {
            FTCreateParams params = FTCreateParams.createParams()
                    .on(IndexDataType.JSON)
                    .prefix(meta.getPrefix());

            client.ftCreate(meta.getIndex(), params,
                    schemaFields.toArray(new SchemaField[0]));
            List<String> fields = schemaFields.stream().map(SchemaField::getName).collect(Collectors.toList());
            log.info("创建索引成功: {}, 可搜索字段数: {}, {}", meta.getIndex(), searchableCount, fields);
        } else {
            log.warn("没有可搜索的字段，跳过索引创建");
        }
    }

    /**
     * 手动重建索引
     */
    public void rebuildIndex(Class<?> entityClass) {
        EntityMeta meta = getEntityMeta(entityClass);
        try {
            // 删除现有索引
            dropIndex(entityClass);
            // 创建新索引
            createIndex(meta);
            // 更新缓存
            structureCache.cacheStructure(meta);
            log.info("手动重建索引完成: {}", meta.getIndex());
        } catch (Exception e) {
            log.error("手动重建索引失败", e);
        }
    }

    /**
     * 强制重建所有索引
     */
    public void rebuildAllIndexes() {
        log.info("开始强制重建所有索引...");
        for (EntityMeta meta : metaCache.values()) {
            try {
                dropIndex(meta.getEntityClass());
                createIndex(meta);
                structureCache.cacheStructure(meta);
                log.info("重建索引完成: {}", meta.getIndex());
            } catch (Exception e) {
                log.error("重建索引失败: {}", meta.getEntityClass().getName(), e);
            }
        }
        log.info("所有索引重建完成");
    }

    /**
     * 清除指定实体类的结构缓存
     */
    public void clearStructureCache(Class<?> entityClass) {
        structureCache.clearCache(entityClass);
    }

    /**
     * 清除所有结构缓存
     */
    public void clearAllStructureCache() {
        structureCache.clearAllCache();
    }
    
    
    
    
    

}