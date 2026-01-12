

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

### 1. 安装
>克隆项目并使用maven命令安装
``` bash
git clone https://gitee.com/cocoknight/redis-jrom.git
```

```
mvn clean install
```

### 2. 添加依赖

```xml
<dependency>
    <groupId>com.dongzili.redis</groupId>
    <artifactId>redis-jrom</artifactId>
    <version>1.0.0</version>
</dependency>

<dependencyManagement>
<dependencies>
    <dependency>
        <groupId>redis.clients</groupId>
        <artifactId>jedis</artifactId>
        <version>6.0.0</version>
    </dependency>
</dependencies>
</dependencyManagement>
```

### 3. 定义实体类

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

### 4. 初始化 RedisJsonTemplate

```java
// 创建 Redis 客户端
JedisPooled client = new JedisPooled("localhost", 6379);

// 初始化模板
RedisJsonTemplate template = new RedisJsonTemplate(client);

// 初始化所有索引
template.initAllIndexes();
```

### 5. 基础操作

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

### 6. 查询操作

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

## demo
``` java 
import com.dongzili.redis.framework.RedisJsonTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import javax.annotation.Resource;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.List;

public class BaseController<T> {

    private final Class<T> tClass;

    // unchecked
    public BaseController(){
        this.tClass = resolveEntityClass();
    }

    private Class<T> resolveEntityClass() {
        Type superClass = getClass().getGenericSuperclass();
        if (superClass instanceof ParameterizedType) {
            ParameterizedType parameterizedType = (ParameterizedType) superClass;
            Type[] actualTypeArguments = parameterizedType.getActualTypeArguments();
            return (Class<T>) actualTypeArguments[0];
        }
        throw new IllegalArgumentException("Class is not parameterized with generic types");
    }

    @Resource
    RedisJsonTemplate redisJsonTemplate;


    @PostMapping("/save")
    public T save(@RequestBody T entity){
        return redisJsonTemplate.save(entity);
    }

    @PostMapping("/saveBatch")
    public Boolean saveBatch(@RequestBody List<T> entities){
        return redisJsonTemplate.saveBatch(entities);
    }


    @PostMapping("/update")
    public T update(@RequestBody T entity){
        return redisJsonTemplate.updateById(entity);
    }

    @GetMapping("/delete")
    public boolean delete(@RequestParam("id") Object id){
        return redisJsonTemplate.deleteById(tClass, id);
    }

    @GetMapping("/get")
    public T get(@RequestParam("id") Object id){
        return redisJsonTemplate.selectById(tClass, id);
    }
}

import com.dongzili.redis.framework.Page;
import com.dzli.jormdemo.custom.domain.Student;
import com.dzli.jormdemo.custom.domain.vo.ReqPage;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/test")
public class TestController extends BaseController<Student>{

    @PostMapping("/page")
    public Page<Student> page(@RequestBody ReqPage page){
        return this.redisJsonTemplate.selectPage(
                Student.class,
                page.getPageNum(),
                page.getPageSize(),
                wrapper -> {
                    // 可以添加排序条件
                    wrapper.orderByDesc(Student::getAge);
                }
        );
    }

    @PostMapping("/list")
    public List<Student> list(){
        return this.redisJsonTemplate.selectList(Student.class,
                wrapper -> wrapper.orderByDesc(Student::getAge));
    }
}


```

## 更多操作

``` java

import com.dongzili.redis.framework.Page;
import com.dongzili.redis.framework.RedisJsonTemplate;
import com.dzli.jormdemo.custom.domain.Student;
import com.google.gson.Gson;
import redis.clients.jedis.JedisPooled;

import java.util.Arrays;
import java.util.List;

public class TestExample2 {

    private static final Gson gson = new Gson();
    
    public static void main(String[] args) {
        // redis8版本
        try (JedisPooled client = new JedisPooled("localhost", 6389)) {
            RedisJsonTemplate template = new RedisJsonTemplate(client);
            
            System.out.println("=== 清理环境 ===");
            try {
                template.dropIndex(Student.class);
                System.out.println("删除旧索引成功");
            } catch (Exception e) {
                System.out.println("删除索引失败或不存在: " + e.getMessage());
            }
            
            // 删除测试数据
            for (int i = 1; i <= 4; i++) {
                client.del("student:100" + i);
            }
            
            System.out.println("\n=== 1. 保存单个实体 ===");
            Student student1 = new Student("1001", "Maya", "Jayavant", 20, "CS");
            student1 = template.save(student1);
            System.out.println("保存成功: " + gson.toJson(student1));
            
            // 验证保存
            Student check = template.selectById(Student.class, "1001");
            System.out.println("根据ID查询: " + gson.toJson(check));
            
            System.out.println("\n=== 2. 批量保存 ===");
            List<Student> students = Arrays.asList(
                new Student("1002", "Oliwia", "Jagoda", 21, "Math"),
                new Student("1003", "John", "Smith", 22, "CS"),
                new Student("1004", "Alice", "Johnson", 19, "Physics")
            );
            template.saveBatch(students);
            System.out.println("批量保存成功");
            
            // 等待索引创建
            try {
                Thread.sleep(2000);
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
            
            // 查看索引信息
            System.out.println("\n=== 索引信息 ===");
            System.out.println(gson.toJson(template.getIndexInfo(Student.class)));
            
            System.out.println("\n=== 3. 简单查询所有 ===");
            List<Student> allStudents = template.selectList(Student.class, wrapper -> {
                // 不添加条件，查询所有
            });
            System.out.println("所有学生数量: " + allStudents.size());
            allStudents.forEach(s -> System.out.println("  " + gson.toJson(s)));
            
            System.out.println("\n=== 4. TEXT字段等值查询 ===");
            List<Student> csStudents = template.selectList(Student.class, wrapper -> {
                wrapper.eq(Student::getDepartment, "CS");
            });
            System.out.println("department=CS的学生数量: " + csStudents.size());
            csStudents.forEach(s -> System.out.println("  " + gson.toJson(s)));
            
            System.out.println("\n=== 5. NUMERIC字段查询 ===");
            List<Student> ageStudents = template.selectList(Student.class, wrapper -> {
                wrapper.gt(Student::getAge, 19);
            });
            System.out.println("age>19的学生数量: " + ageStudents.size());
            ageStudents.forEach(s -> System.out.println("  " + gson.toJson(s)));
            
            System.out.println("\n=== 6. TEXT字段模糊查询 ===");
            List<Student> searchResult = template.searchLike(
                Student.class, 
                Student::getFirstName, 
                "Jo"
            );
            System.out.println("firstName包含'Jo'的学生: " + searchResult.size());
            searchResult.forEach(s -> System.out.println("  " + gson.toJson(s)));
            
            System.out.println("\n=== 7. 多条件查询 ===");
            List<Student> multiCondition = template.selectList(Student.class, wrapper -> {
                wrapper.eq(Student::getDepartment, "CS")
                       .gt(Student::getAge, 19);
            });
            System.out.println("CS系且age>19的学生: " + multiCondition.size());
            multiCondition.forEach(s -> System.out.println("  " + gson.toJson(s)));
            
            System.out.println("\n=== 8. 分页查询 ===");
            Page<Student> page = template.selectPage(
                Student.class, 
                1,
                10,
                wrapper -> {
                    // 可以添加排序条件
                    wrapper.orderByDesc(Student::getAge);
                }
            );
            System.out.println("分页查询 - 总数: " + page.getTotal());
            System.out.println("当前页记录: ");
            page.getRecords().forEach(s -> System.out.println("  " + gson.toJson(s)));
            
            System.out.println("\n=== 9. 更新操作 ===");
            student1.setAge(21);
            template.updateById(student1);
            System.out.println("更新后的年龄: " + template.selectById(Student.class, "1001").getAge());
            
            System.out.println("\n=== 10. 存在性判断 ===");
            boolean exists = template.exists(
                Student.class, 
                Student::getLastName, 
                "Smith"
            );
            System.out.println("是否存在lastName=Smith: " + exists);
            
            System.out.println("\n=== 11. 删除操作 ===");
            template.deleteById(Student.class, "1004");
            Student deleted = template.selectById(Student.class, "1004");
            System.out.println("删除后查询1004: " + (deleted == null ? "null" : gson.toJson(deleted)));
            
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
```

## License

本项目基于 MIT 许可证开源。