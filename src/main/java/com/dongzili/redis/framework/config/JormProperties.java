package com.dongzili.redis.framework.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * JORM配置属性类，绑定配置文件中jorm前缀的配置
 */
@ConfigurationProperties(prefix = "redis-jorm")
public class JormProperties {
    /** 是否启用redis-jrom */
    private boolean enable = true;
    /** 索引前缀 */
    private String indexPrefix = "jorm";
    /** 索引后缀 */
    private String indexSuffix = "idx";
    /** 是否自动创建索引（对应autoCreateIndex） */
    private Boolean autoCreateIndex = true;
    /** 需要扫描的包(@RedisEntity所在的包) */
    private List<String> packagesToScan = new ArrayList<>();
    /** Redis连接配置 */
    private RedisConfig redis = new RedisConfig();

    public Boolean getAutoCreateIndex() {
        return autoCreateIndex;
    }

    public void setAutoCreateIndex(Boolean autoCreateIndex) {
        this.autoCreateIndex = autoCreateIndex;
    }

    public List<String> getPackagesToScan() {
        return packagesToScan;
    }

    public void setPackagesToScan(List<String> packagesToScan) {
        this.packagesToScan = packagesToScan;
    }

    // 内部类：Redis连接属性
    public static class RedisConfig {
        private String host = "localhost";
        private int port = 6379;
        private int database = 1;
        private String username;
        private String password;
        private Integer timeout = 2000;
        private Integer maxTotal = 8;
        private Integer maxIdle = 8;
        private Integer minIdle = 0;

        // getter/setter
        public String getHost() {
            return host;
        }

        public void setHost(String host) {
            this.host = host;
        }

        public int getPort() {
            return port;
        }

        public void setPort(int port) {
            this.port = port;
        }

        public int getDatabase() {
            return database;
        }

        public void setDatabase(int database) {
            this.database = database;
        }

        public String getPassword() {
            return password;
        }

        public void setPassword(String password) {
            this.password = password;
        }

        public int getTimeout() {
            return timeout;
        }

        public void setTimeout(int timeout) {
            this.timeout = timeout;
        }

        public Integer getMaxTotal() {
            return maxTotal;
        }

        public void setMaxTotal(Integer maxTotal) {
            this.maxTotal = maxTotal;
        }

        public Integer getMaxIdle() {
            return maxIdle;
        }

        public void setMaxIdle(Integer maxIdle) {
            this.maxIdle = maxIdle;
        }

        public Integer getMinIdle() {
            return minIdle;
        }

        public void setMinIdle(Integer minIdle) {
            this.minIdle = minIdle;
        }

        public String getUsername() {
            return username;
        }

        public void setUsername(String username) {
            this.username = username;
        }
    }

    // getter/setter
    public boolean isEnable() {
        return enable;
    }

    public void setEnable(boolean enable) {
        this.enable = enable;
    }

    public String getIndexPrefix() {
        return indexPrefix;
    }

    public void setIndexPrefix(String indexPrefix) {
        this.indexPrefix = indexPrefix;
    }

    public String getIndexSuffix() {
        return indexSuffix;
    }

    public void setIndexSuffix(String indexSuffix) {
        this.indexSuffix = indexSuffix;
    }

    public RedisConfig getRedis() {
        return redis;
    }

    public void setRedis(RedisConfig redis) {
        this.redis = redis;
    }
}