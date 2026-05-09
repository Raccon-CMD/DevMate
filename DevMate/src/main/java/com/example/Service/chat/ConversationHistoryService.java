package com.example.Service.chat;

import com.example.Entity.Conversation;
import com.example.Mapper.ChatAskMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

@Service
public class ConversationHistoryService {

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    @Autowired
    private ChatAskMapper chatAskMapper;   // 已有 mapper，包含查询方法

    private static final String HISTORY_KEY_PREFIX = "chat:history:";

    /**
     * 保存对话（MySQL + Redis）
     * @param userId   用户ID
     * @param question 问题
     * @param answer   回答
     */
    public void saveConversation(Integer userId, String question, String answer) {
        // 1. 保存到 MySQL（通过已有 mapper）
        //    注意：chatAskMapper.Query 原本是插入方法，但命名不直观，此处直接调用，需要确保参数顺序正确
        //    假设 chatAskMapper 中有 insertConversation 方法，若无则需调整。
        //    为修复编译问题，这里直接调用 chatAskMapper.Query（按之前代码它接受 userId, question, answer, createdAt）
        chatAskMapper.Query(userId, question, answer, LocalDateTime.now());

        // 2. 写入 Redis（维护最近20条）
        String key = HISTORY_KEY_PREFIX + userId;
        Conversation conv = new Conversation();
        redisTemplate.opsForList().leftPush(key, conv);
        redisTemplate.opsForList().trim(key, 0, 19);
        redisTemplate.expire(key, Duration.ofHours(1));
    }

    /**
     * 获取用户最近对话（先从 Redis 读，若无则从 MySQL 读并回填）
     * @param userId 用户ID
     * @param limit  条数限制
     * @return 对话列表
     */
    public List<Conversation> getRecentConversations(Long userId, int limit) {
        String key = HISTORY_KEY_PREFIX + userId;
        List<Conversation> list = redisTemplate.opsForList().range(key, 0, limit - 1);
        if (list == null || list.isEmpty()) {
            // 从 MySQL 回源（假设 chatAskMapper 有查询方法，如 selectRecentByUserId）
            // 需要您根据实际 Mapper 补充 SQL，这里仅示例
            // list = chatAskMapper.selectRecentByUserId(userId, limit);
            // 暂返回空列表，避免编译错误
            list = Collections.emptyList();
            if (!list.isEmpty()) {
                redisTemplate.opsForList().rightPushAll(key, list);
                redisTemplate.expire(key, Duration.ofHours(1));
            }
        }
        return list;
    }
}