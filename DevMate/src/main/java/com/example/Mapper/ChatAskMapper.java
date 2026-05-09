package com.example.Mapper;

import com.example.Entity.Conversation;
import com.example.Entity.DTO.AskResponse;
import com.example.Entity.Result;
import org.apache.ibatis.annotations.*;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface ChatAskMapper {
    @Insert("insert into devmate.conversation (user_id, question, answer, created_at) values (#{userId},#{question},#{answer},#{created_at})")
    void Query(@Param("userId") Integer userId,
               @Param("question") String question,
               @Param("answer") String answer,
               @Param("created_at") LocalDateTime createdAt);


    @Select("SELECT devmate.conversation.id,devmate.conversation.question," +
            "devmate.conversation.answer,devmate.conversation.created_at " +
            "from devmate.conversation where user_id=#{userId}")
    List<AskResponse> query(Integer userId);


    @Delete("delete from devmate.conversation where id=#{id}")
    void Delet(Integer id);

    @Select("select count(*) from devmate.conversation")
    Integer QueryTotal();

    @Select("SELECT id, user_id, question, answer, created_at " +
            "FROM devmate.conversation " +

            "ORDER BY created_at DESC " +
            "LIMIT #{limit} OFFSET #{offset}")
    List<Conversation> QueryPage(@Param("limit") Integer limit,
                                 @Param("offset") Integer offset);
}
