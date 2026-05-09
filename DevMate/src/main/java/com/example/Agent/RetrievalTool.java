package com.example.Agent;

import org.springframework.ai.vectorstore.VectorStore; // 假设你有一个 RetrievalService，或者直接用 VectorStore
import org.springframework.ai.model.function.FunctionCallback;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class RetrievalTool implements Function<RetrievalTool.Request, RetrievalTool.Response> {

    @Autowired
    private VectorStore vectorStore;

    public record Request(String query, Integer topK) {}
    public record Response(List<Map<String, Object>> documents) {}

    @Override
    public Response apply(Request request) {
        String query = request.query();
        int topK = request.topK() != null ? request.topK() : 5;
        List<org.springframework.ai.document.Document> docs = vectorStore.similaritySearch(
                SearchRequest.builder().query(query).topK(topK).build()
        );
        List<Map<String, Object>> result = docs.stream().map(doc -> {
            Map<String, Object> map = new java.util.HashMap<>();
            map.put("text", doc.getText());
            map.put("metadata", doc.getMetadata());
            return map;
        }).collect(Collectors.toList());
        return new Response(result);
    }

    public static FunctionCallback getCallback(RetrievalTool tool) {
        return FunctionCallback.builder()
                .function("searchKnowledgeBase", tool)
                .description("在企业知识库中搜索与查询相关的内容。参数：query（必填，搜索关键词），topK（可选，返回结果数量，默认5）")
                .inputType(Request.class)
                .build();
    }
}