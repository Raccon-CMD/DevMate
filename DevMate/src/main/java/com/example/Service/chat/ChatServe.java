package com.example.Service.chat;

import com.example.Entity.DTO.AskRequest;
import com.example.Entity.DTO.AskResponse;
import com.example.Entity.Result;

public interface ChatServe {
    Result<AskResponse> Query(AskRequest askRequest);
}
