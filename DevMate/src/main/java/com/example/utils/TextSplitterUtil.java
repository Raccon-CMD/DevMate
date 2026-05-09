package com.example.utils;

import org.springframework.ai.document.Document;
import org.springframework.stereotype.Component;
import java.text.BreakIterator;
import java.util.*;

@Component
public class TextSplitterUtil {

    private static final int MAX_CHUNK_CHARS = 500;   // 目标块大小（字符数），约 250-500 tokens

    /**
     * 使用 NLP 句子边界进行智能分块
     */
    public List<Document> split(String text) {
        if (text == null || text.isBlank()) {
            return List.of();
        }

        // 1. 按句子分割
        List<String> sentences = splitSentences(text);
        if (sentences.isEmpty()) {
            return List.of();
        }

        // 2. 动态合并句子形成块
        List<Document> chunks = new ArrayList<>();
        List<String> currentChunkSentences = new ArrayList<>();
        int currentChunkLen = 0;

        for (String sentence : sentences) {
            int sentenceLen = sentence.length();
            // 如果当前块加上新句子超出限制，则先保存当前块，然后开始新块（可选：添加重叠）
            if (!currentChunkSentences.isEmpty() && currentChunkLen + sentenceLen > MAX_CHUNK_CHARS) {
                chunks.add(createDocumentFromSentences(currentChunkSentences));
                // 重叠处理：将当前块的最后一个句子（或部分重叠字符）放入新块
                List<String> overlap = extractOverlap(currentChunkSentences);
                currentChunkSentences = new ArrayList<>(overlap);
                currentChunkLen = overlap.stream().mapToInt(String::length).sum();
            }
            currentChunkSentences.add(sentence);
            currentChunkLen += sentenceLen;
        }
        // 添加最后一块
        if (!currentChunkSentences.isEmpty()) {
            chunks.add(createDocumentFromSentences(currentChunkSentences));
        }

        return chunks;
    }

    /**
     * 使用 BreakIterator 按句子分割（支持中英文）
     */
    private List<String> splitSentences(String text) {
        List<String> sentences = new ArrayList<>();
        BreakIterator iterator = BreakIterator.getSentenceInstance(Locale.CHINESE); // 中文句子分割
        iterator.setText(text);
        int start = iterator.first();
        int end = iterator.next();
        while (end != BreakIterator.DONE) {
            String sentence = text.substring(start, end).trim();
            if (!sentence.isEmpty()) {
                sentences.add(sentence);
            }
            start = end;
            end = iterator.next();
        }
        return sentences;
    }

    /**
     * 从句子列表创建 Document（可在此添加元数据）
     */
    private Document createDocumentFromSentences(List<String> sentences) {
        String chunkText = String.join("", sentences);
        return new Document(chunkText);
    }

    /**
     * 提取重叠部分：例如将最后一句作为重叠，或者保留最后 OVERLAP_CHARS 字符
     */
    private List<String> extractOverlap(List<String> sentences) {
        if (sentences.isEmpty()) return List.of();
        // 简单策略：保留最后一个句子作为重叠
        return List.of(sentences.get(sentences.size() - 1));
        // 更精细：保留最后 OVERLAP_CHARS 字符对应的句子
    }
}