package com.example.Entity.DTO;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
// SourceDoc.java
public class SourceDoc {
    private Long documentId;
    private String fileName;
    private String chunkText; // 片段
}
