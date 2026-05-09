package com.example.Entity.DTO;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;
@Data
@AllArgsConstructor
@NoArgsConstructor
// AskResponse.java
public class AskResponse {
    private String answer;
    private String question;
    private LocalDateTime createdAt;
    private List<SourceDoc> sources;  // 可选，引用来源
}

