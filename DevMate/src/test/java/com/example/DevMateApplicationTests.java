package com.example;

import com.example.Service.chat.ConversationHistoryService;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient; // 确保导入
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;
import java.util.stream.Collectors;

@SpringBootTest
class DevMateApplicationTests {

    // 1. 直接注入由 Spring AI Ollama Starter 自动配置好的 Bean
    @Test
    void testQuery() {
    }
}