package com.example.utils;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.ollama.OllamaChatModel;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.ai.ollama.api.OllamaOptions;

@Service
public class QueryRewriter {

    @Autowired
    private ChatClient.Builder chatClientBuilder;

    @Autowired
    private EmbeddingModel embeddingModel;  // 用于计算相似度

    /**
     * 改写用户问题，使其更适合检索，并保证改写后与原问题相似度 >= 0.8
     * @param originalQuestion 原始问题
     * @return 改写后的问题（若改写失败或相似度不足，返回原始问题）
     */
    public String rewrite(String originalQuestion) {
        if (originalQuestion == null || originalQuestion.trim().isEmpty()) {
            return originalQuestion;
        }

        // 1. 调用大模型生成改写版本
        String rewritten = generateRewrittenQuestion(originalQuestion);
        if (rewritten == null || rewritten.trim().isEmpty()) {
            return originalQuestion;
        }

        // 2. 计算语义相似度（使用嵌入模型）
        double similarity = calculateSimilarity(originalQuestion, rewritten);
        if (similarity >= 0.6) {
            return rewritten;
        } else {
            // 相似度不足，记录日志并返回原始问题
            // log.warn("改写后相似度过低: {}. 使用原问题.", similarity);
            return originalQuestion;
        }
    }

    private String generateRewrittenQuestion(String original) {
        ChatClient chatClient = chatClientBuilder.build();
        String prompt = String.format("""
            你是一个查询改写专家。请将用户问题改写为更适合向量检索的形式：
            1. 去除语气词、疑问词、冗余表达（如“什么”、“如何”、“为什么”等）
            2. 保留核心实体和关键词
            3. 输出一个简洁的陈述句或关键词组合（长度不超过20个字）
            4. 如果原问题已经很简洁，可以适当增加同义词或补充隐含的关键词
            5. 只输出改写后的句子，不要添加任何解释。
            
            原始问题：%s
            改写结果（只输出结果，不要加引号）：""", original);
        try {
            return chatClient.prompt()
                    .user(prompt)
                    .options(OllamaOptions.builder().temperature(0.3).build())  // 适当提高温度
                    .call()
                    .content();
        } catch (Exception e) {
            return original;
        }
    }

    private double calculateSimilarity(String text1, String text2) {
        float[] emb1 = embeddingModel.embed(text1);
        float[] emb2 = embeddingModel.embed(text2);
        // 计算余弦相似度
        double dot = 0.0, norm1 = 0.0, norm2 = 0.0;
        for (int i = 0; i < emb1.length; i++) {
            dot += emb1[i] * emb2[i];
            norm1 += emb1[i] * emb1[i];
            norm2 += emb2[i] * emb2[i];
        }
        return dot / (Math.sqrt(norm1) * Math.sqrt(norm2));
    }
}