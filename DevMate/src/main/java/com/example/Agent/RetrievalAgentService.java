package com.example.Agent;

import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Slf4j
@Service
public class RetrievalAgentService {

    @Autowired
    private ChatClient.Builder chatClientBuilder;

    @Autowired
    private RetrievalTool retrievalTool;

    private static final int MAX_ITERATIONS = 3;

    // ReAct Prompt 模板（纯文本，不依赖工具调用）
    private static final String REACT_PROMPT = """
        你是一个企业知识库助手。请通过思考-行动-观察的循环来回答用户问题。
        
        你可以使用以下工具：
        searchKnowledgeBase(query, topK) - 在企业知识库中搜索内容
        
        请严格按照以下格式输出（每行一个，不要有多余内容）：
        
        Thought: 你的思考过程
        Action: searchKnowledgeBase(关键词, 数量)
        
        系统会执行 Action 并返回 Observation，然后你继续。
        
        当你有足够信息时，输出：
        Thought: 我现在可以回答了
        Final Answer: 你的最终答案（可以引用检索到的资料）
        
        用户问题：%s
        
        %s
        请开始：
        """;

    public String askWithAgent(String question) {
        ChatClient chatClient = chatClientBuilder.build();
        StringBuilder history = new StringBuilder();

        for (int i = 0; i < MAX_ITERATIONS; i++) {
            // 1. 构建 Prompt
            String prompt = String.format(REACT_PROMPT, question, history.toString());

            // 2. 调用 LLM（纯文本，无工具）
            String response = chatClient.prompt()
                    .user(prompt)
                    .call()
                    .content();

            log.info("第{}轮响应: {}", i+1, response);

            // 3. 解析 Final Answer
            String finalAnswer = extractFinalAnswer(response);
            if (finalAnswer != null) {
                return finalAnswer;
            }

            // 4. 解析 Action
            String action = extractAction(response);
            if (action == null) {
                // 没有 Action，直接返回响应
                return response;
            }

            // 5. 手动执行工具
            String observation = executeAction(action);

            // 6. 追加到历史
            String thought = extractThought(response);
            history.append("Thought: ").append(thought).append("\n");
            history.append("Action: ").append(action).append("\n");
            history.append("Observation: ").append(observation).append("\n\n");
        }

        // 超过最大迭代次数，直接问大模型
        log.warn("超过最大迭代次数，直接回答");
        return chatClient.prompt()
                .system("你是一个知识渊博的助手，请直接回答用户问题。")
                .user(question)
                .call()
                .content();
    }

    // ========== 解析方法 ==========

    private String extractFinalAnswer(String response) {
        Pattern pattern = Pattern.compile("Final Answer:\\s*(.+)", Pattern.DOTALL);
        Matcher matcher = pattern.matcher(response);
        if (matcher.find()) {
            return matcher.group(1).trim();
        }
        return null;
    }

    private String extractThought(String response) {
        Pattern pattern = Pattern.compile("Thought:\\s*(.+?)(?=\\nAction:|\\nFinal Answer:|$)", Pattern.DOTALL);
        Matcher matcher = pattern.matcher(response);
        if (matcher.find()) {
            return matcher.group(1).trim();
        }
        return "";
    }

    private String extractAction(String response) {
        Pattern pattern = Pattern.compile("Action:\\s*(.+?)(?=\\n|$)", Pattern.DOTALL);
        Matcher matcher = pattern.matcher(response);
        if (matcher.find()) {
            return matcher.group(1).trim();
        }
        return null;
    }

    // ========== 手动执行工具 ==========

    private String executeAction(String actionStr) {
        // 解析：searchKnowledgeBase(关键词, 5)
        Pattern pattern = Pattern.compile("(\\w+)\\s*\\(\\s*([^,]+)\\s*,?\\s*(\\d*)\\s*\\)");
        Matcher matcher = pattern.matcher(actionStr);

        if (!matcher.find()) {
            return "错误：无法解析 Action 格式";
        }

        String method = matcher.group(1);
        String query = matcher.group(2).trim();
        int topK = matcher.group(3).isEmpty() ? 5 : Integer.parseInt(matcher.group(3).trim());

        // 去掉可能的引号
        query = query.replace("\"", "").replace("'", "");

        if (!"searchKnowledgeBase".equals(method)) {
            return "错误：未知工具 " + method;
        }

        try {
            // 手动调用检索工具
            var result = retrievalTool.apply(new RetrievalTool.Request(query, topK));
            return formatObservation(result);
        } catch (Exception e) {
            log.error("工具执行失败", e);
            return "错误：工具执行失败 - " + e.getMessage();
        }
    }

    private String formatObservation(RetrievalTool.Response result) {
        List<Map<String, Object>> docs = result.documents();
        if (docs == null || docs.isEmpty()) {
            return "未找到相关文档。";
        }

        StringBuilder sb = new StringBuilder();
        sb.append("找到 ").append(docs.size()).append(" 个相关文档：\n");

        for (int i = 0; i < docs.size(); i++) {
            Map<String, Object> doc = docs.get(i);
            sb.append("\n【文档").append(i + 1).append("】");
            sb.append(" 文件：").append(doc.getOrDefault("fileName", "未知"));
            sb.append("\n内容：").append(doc.getOrDefault("text", "").toString().substring(0, Math.min(200,
                    doc.getOrDefault("text", "").toString().length())));
            sb.append("...\n");
        }

        return sb.toString();
    }
}