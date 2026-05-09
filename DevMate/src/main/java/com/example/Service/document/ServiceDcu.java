package com.example.Service.document;

import com.example.Entity.DTO.DocumentMeta;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@Service
public interface ServiceDcu {
    DocumentMeta Upload(MultipartFile file) throws IOException;

}
