# Redis-JROM

Redis JSON-based Redis Object Mapping Library (JROM) — A JSON object mapping library based on Redis.

## Introduction

Redis-JROM is a lightweight Java library that provides JSON object mapping capabilities on top of Redis, allowing developers to manipulate data in Redis as if they were working with ordinary Java objects.

Key Features:
- **Annotation-driven**: Define entity and field mappings using annotations
- **Lambda Expression Support**: Build query conditions using type-safe Lambda expressions
- **Automatic Index Management**: Automatically manage Redis search index structures
- **Pagination Queries**: Support for pagination and sorting functionality
- **Flexible Query Conditions**: Supports equality, fuzzy matching, range queries, and more

## Project Structure

```
redis-jrom
├── src/main/java/com/dongzili/redis/framework/
│   ├── Condition.java              # Query condition class
│   ├── EntityMeta.java             # Entity metadata
│   ├── FieldMeta.java              # Field metadata
│   ├── LambdaFunction.java         # Lambda function interface
│   ├── LambdaQueryWrapper.java     # Query builder
│   ├── Operator.java               # Operator enum
│   ├── Page.java                   # Pagination result class
│   ├── RedisEntity.java            # Entity annotation
│   ├── RedisField.java             # Field annotation
│   ├── RedisId.java                # ID field annotation
│   └── RedisJsonTemplate.java      # Core operation template class
└── src/main/java/com/dongzili/redis/utils/
    ├── IndexStructureCache.java     # Index structure cache
    ├── LocalDateTimeTimestampTypeAdapter.java # LocalDateTime type adapter
    └── StrUtils.java                # String utility class
```

## Quick Start

### 1. Add Dependency

```xml
<dependency>
    <groupId>com.dongzili.redis</groupId>
    <artifactId>redis-jrom</artifactId>
    <version>1.0.0</version>
</dependency>
```

### 2. Define Entity Class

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

### 3. Initialize RedisJsonTemplate

```java
// Create Redis client
JedisPooled client = new JedisPooled("localhost", 6379);

// Initialize template
RedisJsonTemplate template = new RedisJsonTemplate(client);

// Initialize all indexes
template.initAllIndexes();
```

### 4. Basic Operations

```java
// Save a single object
User user = new User();
user.setId(1L);
user.setName("Zhang San");
user.setEmail("zhangsan@example.com");
user.setAge(25);
template.save(user);

// Query by ID
User foundUser = template.selectById(User.class, 1L);

// Batch save
template.saveBatch(Arrays.asList(user1, user2, user3));

// Update
user.setAge(26);
template.updateById(user);

// Delete
template.deleteById(User.class, 1L);
```

### 5. Query Operations

```java
// Conditional query
List<User> users = template.selectList(User.class, wrapper -> {
    wrapper.eq(User::getName, "Zhang San")
           .gt(User::getAge, 18)
           .orderByDesc(User::getId);
});

// Fuzzy search
List<User> searchResults = template.searchLike(User.class, User::getName, "Zhang");

// Pagination query
Page<User> page = template.selectPage(User.class, 1, 10, wrapper -> {
    wrapper.like(User::getName, "Zhang")
           .orderByDesc(User::getId);
});

// Check existence
boolean exists = template.exists(User.class, User::getEmail, "zhangsan@example.com");
```

## Annotation Reference

| Annotation | Purpose | Attributes |
|------------|---------|------------|
| `@RedisEntity` | Marks a class as a Redis entity | - |
| `@RedisField` | Marks a field as a Redis field | `searchable`: Whether searchable, `weight`: Search weight |
| `@RedisId` | Marks the primary key field | - |

## Supported Query Methods in LambdaQueryWrapper

- `eq(column, value)` - Equal to
- `like(column, value)` - Fuzzy match
- `gt(column, value)` - Greater than
- `lt(column, value)` - Less than
- `between(column, start, end)` - Range query
- `page(page, size)` - Pagination
- `orderByAsc(column)` - Ascending sort
- `orderByDesc(column)` - Descending sort

## Index Management

```java
// View index information
Map<String, Object> info = template.getIndexInfo(User.class);

// Rebuild index
template.rebuildIndex(User.class);

// Rebuild all indexes
template.rebuildAllIndexes();

// Drop index
template.dropIndex(User.class);

// Clear cache
template.clearStructureCache(User.class);
```

## License

This project is open-sourced under the MIT License.