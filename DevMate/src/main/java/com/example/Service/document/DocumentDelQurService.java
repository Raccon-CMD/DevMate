package com.example.Service.document;

import com.example.Entity.DTO.DocumentMeta;
import com.example.Mapper.DocumentMetaMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class DocumentDelQurService implements ServiceDelQur{

    @Autowired
    private DocumentMetaMapper documentMetaMapper;
    @Override
    public void DeletDocement(Integer id) {
        documentMetaMapper.delet(id);
    }

    @Override
    public DocumentMeta query(Integer documentId) {
        return documentMetaMapper.query(documentId);
    }

    @Override
    public List<DocumentMeta> findall(int page, int size, String filename) {
        return documentMetaMapper.FindAll();
    }
}
