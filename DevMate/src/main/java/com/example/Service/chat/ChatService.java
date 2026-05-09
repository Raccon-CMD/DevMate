package com.example.Service.chat;

import com.example.Agent.RetrievalAgentService;
import com.example.Entity.DTO.AskRequest;
import com.example.Entity.DTO.AskResponse;
import com.example.Entity.DTO.SourceDoc;
import com.example.Entity.Result;
import com.example.Mapper.ChatAskMapper;
import com.example.utils.QueryRewriter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.DigestUtils;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
public class ChatService implements ChatServe {

    @Autowired
    private ChatClient.Builder chatClientBuilder;
    @Autowired
    private VectorStore vectorStore;
    @Autowired
    private ConversationHistoryService historyService;
    @Autowired
    private ChatAskMapper chatAskMapper;
    @Autowired
    private RetrievalAgentService retrievalAgentService;
    @Autowired
    private QueryRewriter queryRewriter;
    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    // ========== 对外统一接口 ==========
    @Override
    public Result<AskResponse> Query(AskRequest askRequest) {
        String question = askRequest.getQuestion();
        if (question == null || question.trim().isEmpty()) {
            return Result.badRequest("问题不能为空");
        }

        // 1. 查询改写（提升检索效果）
        String rewrittenQuestion = queryRewriter.rewrite(question);
        log.info("原始问题: {}", question);
        log.info("改写后问题: {}", rewrittenQuestion);
        // 1. 检索知识库（取 top3）
        List<Document> docs = retrieve(question, 3);

        // 2. 判断检索结果是否与问题相关
        if (isRelevant(docs, question)) {
            // 有相关知识 → 走固定 RAG（快速、带引用来源）
            log.info("检测到相关知识，使用固定 RAG 流程");
            return fixedRagResponse(askRequest, docs);
        } else {
            // 无相关知识或相关性低 → 交给智能体（让模型自主决策）
            log.info("未找到相关知识，切换到智能体模式");
            return askWithAgent(askRequest);
        }
    }

    /**
     * 生成缓存key：问题 + 文档块哈希
     */
    private String generateCacheKey(String question, List<Document> docs) {
        String docsHash = docs.stream()
                .map(Document::getText)
                .collect(Collectors.joining())
                .hashCode() + "";
        return "llm:answer:" + DigestUtils.md5DigestAsHex((question + docsHash).getBytes());
    }

    // ========== 固定 RAG 流程 ==========
    private Result<AskResponse> fixedRagResponse(AskRequest askRequest, List<Document> docs) {
        String question = askRequest.getQuestion();
        String cacheKey = generateCacheKey(question, docs);
        // 1. 尝试从缓存获取
        AskResponse cached = (AskResponse) redisTemplate.opsForValue().get(cacheKey);
        if (cached != null) {
            log.info("命中缓存，问题: {}", question);
            // 注意：回复中的 sources 可能需要重新构建（因为docs元数据可能变，但内容一样可以复用）
            // 这里简单使用缓存的 answer 和原始 docs 构建响应
            AskResponse response = new AskResponse();
            response.setAnswer(cached.getAnswer());
            response.setSources(docs.stream().map(this::convertToSourceDoc).collect(Collectors.toList()));
            response.setCreatedAt(LocalDateTime.now());
            historyService.saveConversation(askRequest.getUserId(), question, response.getAnswer());
            return Result.success(response);
        }
        ChatClient chatClient = chatClientBuilder.build();

        // 构建上下文
        String context = docs.stream()
                .map(Document::getText)
                .collect(Collectors.joining("\n---\n"));

        // 调用大模型
        String answer = chatClient.prompt()
                .system("你是一个企业知识助手，请基于提供的资料回答用户问题。")
                .user(String.format("资料：\n%s\n\n用户问题：%s", context, question))
                .call()
                .content();

        // 保存对话记录
        AskResponse response = new AskResponse();
        response.setAnswer(answer);
        response.setSources(docs.stream().map(this::convertToSourceDoc).collect(Collectors.toList()));
        response.setCreatedAt(LocalDateTime.now());

        // 3. 存入缓存
        redisTemplate.opsForValue().set(cacheKey, response, Duration.ofMinutes(5));

        historyService.saveConversation(askRequest.getUserId(), question, response.getAnswer());

        return Result.success(response);
    }

    // ========== 智能体流程 ==========
    public Result<AskResponse> askWithAgent(AskRequest askRequest) {
        String question = askRequest.getQuestion();
        try {
            String answer = retrievalAgentService.askWithAgent(question);

            AskResponse response = new AskResponse();
            response.setAnswer(answer);
            response.setCreatedAt(LocalDateTime.now());
            response.setSources(List.of()); // 智能体答案不含结构化来源，前端可展示纯文本

            historyService.saveConversation(askRequest.getUserId(), question, response.getAnswer());

            return Result.success(response);
        } catch (Exception e) {
            log.error("智能体处理失败", e);
            return Result.error("智能体处理失败，请稍后重试");
        }
    }
    /**
     * 判断检索结果是否与问题相关（关键词匹配）
     */
    private boolean isRelevant(List<Document> documents, String question) {
        if (documents == null || documents.isEmpty()) {
            return false;
        }

        // 提取问题中的关键词（去掉常见虚词）
        String[] keywords = question.split("[的,是,都,谁,什么,怎么,如何,吗,呢,哪些,和,与,在,有,个]");

        for (Document doc : documents) {
            String text = doc.getText().toLowerCase();

            int matchCount = 0;
            for (String keyword : keywords) {
                if (keyword.length() >= 2 && text.contains(keyword.toLowerCase())) {
                    matchCount++;
                }
            }

            if (matchCount >= 2 || (keywords.length > 0 && matchCount >= keywords.length * 0.3)) {
                return true;
            }
        }
        return false;
    }

    private SourceDoc convertToSourceDoc(Document document) {
        SourceDoc sourceDoc = new SourceDoc();
        Object docIdObj = document.getMetadata().get("sourceDocumentId");
        if (docIdObj instanceof Number) {
            sourceDoc.setDocumentId(((Number) docIdObj).longValue());
        } else if (docIdObj != null) {
            sourceDoc.setDocumentId(Long.parseLong(docIdObj.toString()));
        }
        sourceDoc.setFileName((String) document.getMetadata().get("fileName"));
        sourceDoc.setChunkText(document.getText());
        return sourceDoc;
    }

    @Cacheable(value = "vectorSearch", key = "#query + '_' + #topK")
    public List<Document> retrieve(String query, int topK) {
        SearchRequest request = SearchRequest.builder().query(query).topK(topK).build();
        return vectorStore.similaritySearch(request);
    }
}