package com.example.tasks.config;

import com.fasterxml.jackson.annotation.JsonTypeInfo;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.jsontype.BasicPolymorphicTypeValidator;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.data.redis.serializer.StringRedisSerializer;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

import static com.example.tasks.util.Constants.Cache.*;

@Configuration
@EnableCaching
public class CacheConfig {

    @Value("${spring.application.name}")
    private String applicationName;

    @Value("${cache.ttl.default}")
    private long defaultTtl;

    @Value("${cache.ttl.tasks}")
    private long tasksTtl;

    @Value("${cache.ttl.users-by-id}")
    private long usersTtl;

    @Value("${cache.ttl.executors}")
    private long executorsTtl;

    @Value("${cache.ttl.task-audits}")
    private long taskAuditsTtl;

    @Value("${cache.ttl.task-audits-by-task-id}")
    private long taskAuditsByTaskIdTtl;

    @Bean
    public RedisCacheManager cacheManager(RedisConnectionFactory redisConnectionFactory, ObjectMapper objectMapper) {
        BasicPolymorphicTypeValidator validator = BasicPolymorphicTypeValidator.builder()
                .allowIfSubType(PACKAGE_TASKS)
                .allowIfSubType(PACKAGE_JAVA_UTIL)
                .allowIfSubType(PACKAGE_JAVA_TIME)
                .allowIfSubType(PACKAGE_JAVA_LANG)
                .build();

        ObjectMapper redisObjectMapper = objectMapper.copy();

        redisObjectMapper.activateDefaultTyping(validator, ObjectMapper.DefaultTyping.EVERYTHING, JsonTypeInfo.As.PROPERTY);

        GenericJackson2JsonRedisSerializer serializer = new GenericJackson2JsonRedisSerializer(redisObjectMapper);

        RedisCacheConfiguration defaultConfig = RedisCacheConfiguration.defaultCacheConfig()
                .entryTtl(Duration.ofMinutes(defaultTtl))
                .disableCachingNullValues()
                .computePrefixWith(cacheName -> applicationName + KEY_SEPARATOR + cacheName + KEY_SEPARATOR)
                .serializeKeysWith(RedisSerializationContext.SerializationPair.fromSerializer(new StringRedisSerializer()))
                .serializeValuesWith(RedisSerializationContext.SerializationPair.fromSerializer(serializer));

        Map<String, RedisCacheConfiguration> cacheConfigurations = new HashMap<>();

        cacheConfigurations.put(TASKS, defaultConfig.entryTtl(Duration.ofMinutes(tasksTtl)));
        cacheConfigurations.put(USERS_BY_ID, defaultConfig.entryTtl(Duration.ofMinutes(usersTtl)));
        cacheConfigurations.put(EXECUTORS, defaultConfig.entryTtl(Duration.ofMinutes(executorsTtl)));
        cacheConfigurations.put(TASK_AUDITS, defaultConfig.entryTtl(Duration.ofMinutes(taskAuditsTtl)));
        cacheConfigurations.put(TASK_AUDITS_BY_TASK_ID, defaultConfig.entryTtl(Duration.ofMinutes(taskAuditsByTaskIdTtl)));

        return RedisCacheManager.builder(redisConnectionFactory)
                .cacheDefaults(defaultConfig)
                .withInitialCacheConfigurations(cacheConfigurations)
                .build();
    }
}
