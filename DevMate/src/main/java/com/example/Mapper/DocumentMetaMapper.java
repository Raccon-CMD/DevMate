package com.example.Mapper;

import com.example.Entity.DTO.DocumentMeta;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface DocumentMetaMapper {
    /**
     * 插入文档元数据（自动生成主键ID）
     */
         /* 插入文档元数据，自动生成主键ID
     */
    @Insert("INSERT INTO document_meta(file_name, file_path, upload_time) " +
            "VALUES(#{fileName}, #{filePath},#{uploadTime})")
    @Options(useGeneratedKeys = true, keyProperty = "documentID")
    void insert(DocumentMeta meta);

    @Delete("delete from devmate.document_meta where id=#{id}")
    void delet(Integer id);

    @Select("select * from devmate.document_meta where id=#{id}")
    DocumentMeta query(Integer documentId);

    @Select("select * from devmate.document_meta")
    List<DocumentMeta> FindAll();
}
