package com.example.utils;

import org.springframework.cache.CacheManager;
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

@Configuration
@EnableCaching
public class RedisCacheConfig {

    @Bean
    public CacheManager cacheManager(RedisConnectionFactory connectionFactory) {
        // 默认配置
        RedisCacheConfiguration defaultConfig = RedisCacheConfiguration.defaultCacheConfig()
                .entryTtl(Duration.ofMinutes(10))
                .serializeKeysWith(RedisSerializationContext.SerializationPair.fromSerializer(new StringRedisSerializer()))
                .serializeValuesWith(RedisSerializationContext.SerializationPair.fromSerializer(new GenericJackson2JsonRedisSerializer()));

        // 个性化配置
        Map<String, RedisCacheConfiguration> cacheConfigurations = new HashMap<>();
        // 大模型回答缓存：5分钟（避免数据陈旧）
        cacheConfigurations.put("llmAnswer", defaultConfig.entryTtl(Duration.ofMinutes(5)));
        // 向量检索结果缓存：2分钟（知识库更新频繁时可缩短）
        cacheConfigurations.put("vectorSearch", defaultConfig.entryTtl(Duration.ofMinutes(2)));
        // 文档列表缓存：10分钟
        cacheConfigurations.put("documentList", defaultConfig.entryTtl(Duration.ofMinutes(10)));
        // 用户对话历史缓存：30分钟
        cacheConfigurations.put("conversationHistory", defaultConfig.entryTtl(Duration.ofMinutes(30)));

        return RedisCacheManager.builder(connectionFactory)
                .cacheDefaults(defaultConfig)
                .withInitialCacheConfigurations(cacheConfigurations)
                .build();
    }
}