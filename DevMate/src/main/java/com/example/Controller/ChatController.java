package com.example.Controller;

import com.example.Entity.DTO.AskRequest;
import com.example.Entity.DTO.AskResponse;
import com.example.Entity.PageResult;
import com.example.Entity.Result;
import com.example.Service.chat.ChatMessage;
import com.example.Service.chat.ChatServe;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/chat")
@CrossOrigin(origins = "*")
public class ChatController {
    @Autowired
    private ChatServe chatServe;
    @Autowired
    private ChatMessage chatMessage;

    //用户询问问题并记录在数据库中
    @PostMapping("/ask")
    public Result<AskResponse> Chat(@RequestBody AskRequest askRequest) {
        return chatServe.Query(askRequest);
    }

    //根据用户ID查询用户的问题以及回答
    @GetMapping("/history/{userId}")
    public Result<List<AskResponse>> query(@PathVariable Integer userId) {
        List<AskResponse> Message = chatMessage.Query(userId);
        return Result.success(Message);
    }

    //根据用户id进行删除用户的问题和回答
    @DeleteMapping("/history/user/{id}")
    public Result Delet(@PathVariable Integer id) {
        chatMessage.delet(id);
        return Result.success();
    }

    //查询所有用户的问题以及回复

    @GetMapping("/admin/all")
    public Result<PageResult> FindAll(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size) {
        PageResult PageResult = chatMessage.findall(page, size);
        return Result.success(PageResult);
    }


}
