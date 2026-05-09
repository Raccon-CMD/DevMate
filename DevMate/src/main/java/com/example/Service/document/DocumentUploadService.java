package com.example.Service.document;

import com.example.Entity.DTO.DocumentMeta;
import com.example.Mapper.DocumentMetaMapper;
import com.example.utils.FileParserUtil;
import com.example.utils.TextSplitterUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
public class DocumentUploadService implements ServiceDcu {

    @Autowired
    private VectorStore vectorStore;

    @Autowired
    private FileParserUtil fileParserUtil;      // 之前提供的文件解析工具

    @Autowired
    private DocumentMetaMapper documentMetaMapper;

    @Autowired
    private TextSplitterUtil textSplitterUtil;

    /**
     * 上传文档并处理
     *
     * @param file 上传的文件
     * @return 上传响应
     */
    @Transactional(rollbackFor = Exception.class)  // 事务：Chroma 失败则 MySQL 回滚
    public DocumentMeta Upload(MultipartFile file) throws IOException {
        // 1. 校验文件
        validateFile(file);

        // 2. 解析文件内容
        String rawText = "";
        // 解析失败
        try {
            rawText = fileParserUtil.parse(file);
        } catch (Exception e) {
            throw new RuntimeException("文件解析失败: " + e.getMessage());
        }
        if (rawText == null || rawText.isBlank()) {
            throw new RuntimeException("文件内容为空");
        }
// 分块为空，分块，嵌入再存入向量库
        List<Document> split = textSplitterUtil.split(rawText);
        if (split.isEmpty()){
            throw new RuntimeException("文本分块结果为空");
        }


        //获取文件的原始路径!由于http协议，在上传文件时无法获得文件的原始路径，因此这里改成存储路径

        String filePath = saveFile(file);
// 4. 先保存文档元数据到 MySQL（获得自增ID）
        DocumentMeta meta = new DocumentMeta();
        meta.setFileName(file.getOriginalFilename());
        meta.setUploadTime(LocalDateTime.now());
        meta.setFilePath(filePath);

        documentMetaMapper.insert(meta);
        Long documentId = meta.getDocumentID();   // 注意：MyBatis 自动回填的是 id 字段，不是 getDocumentID()

// 5. 为每个 chunk 绑定来源文档ID（使用数据库自增ID）
        String fileName = file.getOriginalFilename();

        for (Document chunk:split) {
            chunk.getMetadata().put("sourceDocumentId", documentId);
            chunk.getMetadata().put("fileName", fileName);
        }
// 6. 向量化并存入 Chroma（仅此一次，且必须抛出异常以保证事务回滚）
        try {
            vectorStore.add(split);
            log.info("向量存储成功，文档ID: {}, 块数: {}", documentId, split.size());
        } catch (Exception e) {
            log.error("向量存储失败，文档ID: {}", documentId, e);
            throw new RuntimeException("向量库写入失败: " + e.getMessage());
        }

        // 7. 返回响应（仅四个字段）
        DocumentMeta response = new DocumentMeta();
        response.setDocumentID(documentId);
        response.setFileName(fileName);
        response.setUploadTime(LocalDateTime.now());
        return response;
    }

    private void validateFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new RuntimeException("文件不能为空");
        }
        if (file.getSize() > 50 * 1024 * 1024) { // 50MB 字节
            throw new RuntimeException("文件大小超过限制（最大50MB）");
        }
        String name = file.getOriginalFilename();
        if (name == null || !name.matches(".*\\.(pdf|txt|docx|md)$")) {
            throw new RuntimeException("不支持的文件类型");
        }
    }

    @Value("${file.storage-path:./uploads}")
    private String storagePath;

    private String saveFile(MultipartFile file) throws IOException {
        // 创建存储目录
        File dir = new File(storagePath);
        if (!dir.exists()) {
            dir.mkdirs();
        }

        // 生成唯一文件名
        String originalFilename = file.getOriginalFilename();
        String extension = originalFilename.substring(originalFilename.lastIndexOf("."));
        String newFileName = UUID.randomUUID().toString() + extension;
        String filePath = storagePath + File.separator + newFileName;

        // 保存文件
        File dest = new File(filePath);
        file.transferTo(dest);
        return filePath;
    }
}