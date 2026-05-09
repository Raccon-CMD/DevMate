package com.example.Controller;

import com.example.Entity.DTO.DocumentMeta;
import com.example.Entity.Result;

import com.example.Service.document.DocumentDelQurService;
import com.example.Service.document.DocumentUploadService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

//管理者上传，删除文档
@RestController
@RequestMapping("/api/documents")
public class DocumentController {
    @Autowired
    private DocumentUploadService documentUploadService;
    @Autowired
    private DocumentDelQurService documentDelQurService;

    @PostMapping("/upload")
    public Result<DocumentMeta> Upload(@RequestParam("file") MultipartFile file) throws IOException {
        DocumentMeta upload = documentUploadService.Upload(file);
        return Result.success("文档上传成功", upload);
    }

    //删除文档
    @DeleteMapping("/{documentId}")//这里是路径参数
    public void Delet(@PathVariable("documentId") Integer documentId) {  //删除id的文档
        documentDelQurService.DeletDocement(documentId);
    }

    //根据id查询文档
    @GetMapping("{documentId}")
    public Result<DocumentMeta> Query(@PathVariable("documentId") Integer documentId) {
        DocumentMeta documentMeta = documentDelQurService.query(documentId);
        return Result.success(documentMeta);
    }


    @GetMapping("/list")
    public Result<List<DocumentMeta>> FindAll(@RequestParam(name = "page",defaultValue = "1") int page,
                                       @RequestParam(name = "size",defaultValue = "10") int size,
                                       @RequestParam(name = "fileName",required = false) String filename) {
        List<DocumentMeta> findall = documentDelQurService.findall(page, size, filename);
        return Result.success(findall);
    }
}
