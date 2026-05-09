package com.example.Service.document;

import com.example.Entity.DTO.DocumentMeta;

import java.util.List;


public interface ServiceDelQur {

    void DeletDocement(Integer id);

    DocumentMeta query(Integer documentId);

    List<DocumentMeta> findall(int page, int size, String filename);
}
