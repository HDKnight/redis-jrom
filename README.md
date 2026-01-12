

# Redis-JROM

Redis JSON ORM(JROM) - 一个基于RedisJson和Redisearch的JSON对象ORM映射库,借鉴了MybatisPlus的lambda风格。

## 简介

Redis-JROM 是一个轻量级的 Java 库，它在 Redis 的基础上提供 JSON 对象映射能力，使得开发者可以像操作普通 Java 对象一样操作 Redis 中的数据。

```
使用docker安装最新的redis8版本
docker pull redis:latest
docker run -d --name redis8 -p 6389:6379 redis:latest
```

主要特性：
- **注解驱动**：通过注解定义实体和字段映射
- **Lambda 表达式支持**：使用类型安全的 Lambda 表达式构建查询条件
- **自动索引管理**：自动管理 Redis 搜索索引结构
- **分页查询**：支持分页和排序功能
- **灵活的查询条件**：支持等于、模糊匹配、范围查询等

## 项目结构

```
redis-jrom
├── src/main/java/com/dongzili/redis/framework/
│   ├── Condition.java              # 查询条件类
│   ├── EntityMeta.java             # 实体元信息
│   ├── FieldMeta.java              # 字段元信息
│   ├── LambdaFunction.java         # Lambda 函数接口
│   ├── LambdaQueryWrapper.java     # 查询构建器
│   ├── Operator.java               # 操作符枚举
│   ├── Page.java                   # 分页结果类
│   ├── RedisEntity.java            # 实体注解
│   ├── RedisField.java             # 字段注解
│   ├── RedisId.java                # ID字段注解
│   ├── RedisJsonTemplate.java      # 核心操作模板类
│   └── config/
│       ├── JormAutoConfiguration.java # Spring自动配置类
│       └── JormProperties.java     # 配置属性类
└── src/main/java/com/dongzili/redis/utils/
    ├── IndexStructureCache.java     # 索引结构缓存
    ├── LocalDateTimeTimestampTypeAdapter.java # LocalDateTime 类型适配器
    ├── PackageAnnotationScanner.java # 注解扫描器
    └── StrUtils.java                # 字符串工具类
```

## 快速开始

### 1. 添加依赖

```xml
<dependency>
    <groupId>com.dongzili.redis</groupId>
    <artifactId>redis-jrom</artifactId>
    <version>1.0.0</version>
</dependency>
```

### 2. 定义实体类

```java
import com.dongzili.redis.framework.RedisEntity;
import com.dongzili.redis.framework.RedisField;
import com.dongzili.redis.framework.RedisId;

@RedisEntity
public class User {
    @RedisId
    private Long id;
    
    @RedisField(searchable = true, weight = 1.0)
    private String name;
    
    @RedisField(searchable = true, weight = 0.5)
    private String email;
    
    private Integer age;
    
    // getters and setters
}
```

### 3. 初始化 RedisJsonTemplate

```java
// 创建 Redis 客户端
JedisPooled client = new JedisPooled("localhost", 6379);

// 初始化模板
RedisJsonTemplate template = new RedisJsonTemplate(client);

// 初始化所有索引
template.initAllIndexes();
```

### 4. 基础操作

```java
// 保存单个对象
User user = new User();
user.setId(1L);
user.setName("张三");
user.setEmail("zhangsan@example.com");
user.setAge(25);
template.save(user);

// 根据ID查询
User foundUser = template.selectById(User.class, 1L);

// 批量保存
template.saveBatch(Arrays.asList(user1, user2, user3));

// 更新
user.setAge(26);
template.updateById(user);

// 删除
template.deleteById(User.class, 1L);
```

### 5. 查询操作

```java
// 条件查询
List<User> users = template.selectList(User.class, wrapper -> {
    wrapper.eq(User::getName, "张三")
           .gt(User::getAge, 18)
           .orderByDesc(User::getId);
});

// 模糊搜索
List<User> searchResults = template.searchLike(User.class, User::getName, "张");

// 分页查询
Page<User> page = template.selectPage(User.class, 1, 10, wrapper -> {
    wrapper.like(User::getName, "张")
           .orderByDesc(User::getId);
});

// 检查是否存在
boolean exists = template.exists(User.class, User::getEmail, "zhangsan@example.com");
```

## 注解说明

| 注解 | 作用 | 属性 |
|------|------|------|
| `@RedisEntity` | 标记一个类为 Redis 实体 | - |
| `@RedisField` | 标记一个字段为 Redis 字段 | `searchable`: 是否可搜索, `weight`: 搜索权重 |
| `@RedisId` | 标记主键字段 | - |

## LambdaQueryWrapper 支持的查询方法

- `eq(column, value)` - 等于
- `like(column, value)` - 模糊匹配
- `gt(column, value)` - 大于
- `lt(column, value)` - 小于
- `between(column, start, end)` - 范围查询
- `page(page, size)` - 分页
- `orderByAsc(column)` - 升序排序
- `orderByDesc(column)` - 降序排序

## 索引管理

```java
// 查看索引信息
Map<String, Object> info = template.getIndexInfo(User.class);

// 重建索引
template.rebuildIndex(User.class);

// 重建所有索引
template.rebuildAllIndexes();

// 删除索引
template.dropIndex(User.class);

// 清除缓存
template.clearStructureCache(User.class);
```

## Spring Boot 集成

### 配置 application.yml

```yaml
jorm:
  enable: true
  auto-create-index: true
  index-prefix: "jorm:"
  index-suffix: ":idx"
  packages-to-scan:
    - "com.example.entity"
  redis:
    host: localhost
    port: 6379
    database: 0
    timeout: 5000
    max-total: 20
    max-idle: 10
    min-idle: 5
```

配置完成后，`RedisJsonTemplate` 将自动注入到 Spring 容器中，可直接通过 `@Autowired` 注入使用。

## License

本项目基于 MIT 许可证开源。