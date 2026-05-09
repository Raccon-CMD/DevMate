package com.example.utils;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.xwpf.extractor.XWPFWordExtractor;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Set;

@Component
public class FileParserUtil {

    private static final Set<String> SUPPORTED_EXTENSIONS = Set.of(".pdf", ".txt", ".md", ".docx");

    public static String parse(MultipartFile file) throws IOException {
        // 防御 null 输入
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("File must not be null or empty");
        }

        String fileName = file.getOriginalFilename();
        if (fileName == null || !fileName.contains(".")) {
            throw new IllegalArgumentException("Invalid filename: " + fileName);
        }

        String extension = fileName.substring(fileName.lastIndexOf('.')).toLowerCase();

        if (!SUPPORTED_EXTENSIONS.contains(extension)) {
            throw new IllegalArgumentException("Unsupported file type: " + extension);
        }

        try (InputStream is = file.getInputStream()) {
            return switch (extension) {
                case ".pdf" -> parsePdf(is);
                case ".txt", ".md" -> new String(is.readAllBytes(), StandardCharsets.UTF_8);
                case ".docx" -> parseDocx(is);
                default -> throw new IllegalStateException("Unexpected: " + extension);
            };
        }
    }

    private static String parsePdf(InputStream is) throws IOException {
        try (PDDocument document = Loader.loadPDF(is.readAllBytes())) {  // 使用 Loader 类
            PDFTextStripper stripper = new PDFTextStripper();
            stripper.setSortByPosition(true);
            return stripper.getText(document);
        }
    }

    private static String parseDocx(InputStream is) throws IOException {
        try (XWPFDocument document = new XWPFDocument(is);
             XWPFWordExtractor extractor = new XWPFWordExtractor(document)) {
            return extractor.getText();
        }
    }
}