package com.example.Service.chat;

import com.example.Entity.DTO.AskResponse;
import com.example.Entity.PageResult;
import com.example.Entity.Result;

import java.util.List;

public interface ChatMessage {
    List<AskResponse> Query(Integer userId);

    void delet(Integer id);

    PageResult findall(Integer page,Integer size);
}
