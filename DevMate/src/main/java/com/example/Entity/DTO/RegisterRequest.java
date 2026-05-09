package com.example.Entity.DTO;

import lombok.Data;

@Data
public class RegisterRequest {
    private Long id;        // 用户自定义ID（或由系统生成，按你需求）
    private String password;
    private String username; // 可选
}