package com.example.Service.chat;

import com.example.Entity.Conversation;
import com.example.Entity.DTO.AskResponse;
import com.example.Entity.PageResult;
import com.example.Entity.Result;
import com.example.Mapper.ChatAskMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
@Service
public class ChatMessageService implements ChatMessage{
    @Autowired
    private ChatAskMapper chatAskMapper;
    @Override
    public List<AskResponse> Query(Integer userId) {
        List<AskResponse> Mes=chatAskMapper.query(userId);
        return Mes;
    }

    @Override
    public void delet(Integer id) {
        chatAskMapper.Delet(id);
    }

    @Override
    public PageResult findall(Integer page,Integer size) {
        //计算偏移量
        int offset = (page - 1) * size;
        //查询总记录数
        Integer total=chatAskMapper.QueryTotal();
        //查询每页的数据
        List<Conversation> conversations =chatAskMapper.QueryPage(page,offset);

        PageResult<Object> objectPageResult = new PageResult<>();
        objectPageResult.setPage(page);
        objectPageResult.setSize(size);
        objectPageResult.setTotal(total);
        objectPageResult.setResource(conversations);

        return objectPageResult;
    }
}
