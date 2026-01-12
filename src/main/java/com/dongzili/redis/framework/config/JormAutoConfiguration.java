package com.dongzili.redis.framework.config;

import com.dongzili.redis.framework.RedisJsonTemplate;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.commons.pool2.impl.GenericObjectPool;
import org.json.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import redis.clients.jedis.*;

import javax.annotation.Resource;
import java.lang.reflect.Field;

/**
 * Redis JORM自动配置类，负责初始化核心Bean
 */
@Configuration
@ConditionalOnProperty(prefix = "redis-jorm", name = "enable", havingValue = "true", matchIfMissing = true)
@EnableConfigurationProperties(JormProperties.class) // 启用配置属性
public class JormAutoConfiguration  {
    private static final Logger log = LoggerFactory.getLogger(JormAutoConfiguration .class);

    private final JormProperties jormProperties;

    // 通过构造器注入
    public JormAutoConfiguration(JormProperties jormProperties) {
        this.jormProperties = jormProperties;
    }


    @Bean
    @Primary
    public JedisPoolConfig jedisPoolConfig() {
        JedisPoolConfig poolConfig = new JedisPoolConfig();
        poolConfig.setMaxTotal(jormProperties.getRedis().getMaxTotal());
        poolConfig.setMaxIdle(jormProperties.getRedis().getMaxIdle());
        poolConfig.setMinIdle(jormProperties.getRedis().getMinIdle());
        poolConfig.setTestOnBorrow(true);
        poolConfig.setTestOnReturn(true);
        poolConfig.setTestWhileIdle(true);
        return poolConfig;
    }
    @Bean
    @Primary
    public JedisClientConfig jedisClientConfig() {
        DefaultJedisClientConfig.Builder builder = DefaultJedisClientConfig.builder()
                .database(jormProperties.getRedis().getDatabase());

        if (jormProperties.getRedis().getPassword() != null &&
                !jormProperties.getRedis().getPassword().isEmpty()) {
            builder.password(jormProperties.getRedis().getPassword());
        }

        if (jormProperties.getRedis().getTimeout() >= 0) {
            builder.timeoutMillis(jormProperties.getRedis().getTimeout());
        }

        return builder.build();
    }


    @Bean
    @Primary
    public JedisPooled jedisPooled(JedisClientConfig jedisClientConfig) {
        JormProperties.RedisConfig redisConfig = jormProperties.getRedis();
        HostAndPort hostAndPort = new HostAndPort(
                jormProperties.getRedis().getHost(),
                jormProperties.getRedis().getPort()
        );
        try{
            JedisPooled jedisPooled = new JedisPooled(hostAndPort, jedisClientConfig);
            // 执行ping命令，强制触发连接池获取资源
            String pong = jedisPooled.ping();
            if (!"PONG".equals(pong)) {
                throw new RuntimeException("Redis ping响应异常，预期PONG，实际：" + pong);
            }
            log.info("Redis连接池初始化成功！host: {}, port: {}, database: {}, 池状态：已打开",
                    redisConfig.getHost(), redisConfig.getPort(), redisConfig.getDatabase());
            return jedisPooled;
        }catch (Exception e){
            // 分类提示异常原因，方便排查
            String errorMsg = "Redis连接池初始化失败！请按以下顺序排查：\n" +
                    "1. Redis服务是否启动（执行命令：redis-cli -h " + redisConfig.getHost() + " -p " + redisConfig.getPort() + " ping）\n" +
                    "2. 配置的host/port是否正确（当前配置：" + redisConfig.getHost() + ":" + redisConfig.getPort() + "）\n" +
                    "3. Redis密码是否正确（若配置了密码）\n" +
                    "4. Redis数据库是否存在（当前配置：database=" + redisConfig.getDatabase() + "）";
            log.error(errorMsg, e);
            throw new RuntimeException(errorMsg + "\n具体异常：" + e.getMessage(), e);
        }
    }

    /**
     * 初始化RedisJsonTemplate（核心Bean，支持自动注入）
     */
    @Bean
    public RedisJsonTemplate redisJsonTemplate(JedisPooled jedisPooled) {
        // 从配置中读取autoCreateIndex（对应jorm.enable）
        RedisJsonTemplate template = new RedisJsonTemplate(jedisPooled, jormProperties);
        try{
            template.init();
        }catch (Exception e){
            log.error("RedisJsonTemplate初始化失败！", e);
        }

        // 若需要传递索引前缀/后缀，可扩展RedisJsonTemplate的构造器/setter
        try {
            ObjectMapper objectMapper = new ObjectMapper();
            log.info("RedisJsonTemplate初始化完成，自动创建索引：{}", objectMapper.writeValueAsString(jormProperties));
        } catch (JsonProcessingException e) {
            throw new RuntimeException(e);
        }
        return template;
    }
}