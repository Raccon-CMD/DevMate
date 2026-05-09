package com.example.Controller;

import com.example.Entity.DTO.LoginRequest ;
import com.example.Entity.DTO.RegisterRequest;
import com.example.Entity.DTO.AuthResponse;
import com.example.Entity.Result;
import com.example.Service.auth.UserService ;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@CrossOrigin(origins = "*")
@RequiredArgsConstructor
public class AdminController {

    private final UserService userService;

    @PostMapping("/register")
    public Result<AuthResponse> register(@RequestBody RegisterRequest request) {
        try {
            AuthResponse response = userService.register(request);
            return Result.success("注册成功", response);
        } catch (Exception e) {
            return Result.badRequest(e.getMessage());
        }
    }

    @PostMapping("/login")
    public Result<AuthResponse> login(@RequestBody LoginRequest request) {
        try {
            AuthResponse response = userService.login(request);
            return Result.success("登录成功", response);
        } catch (Exception e) {
            return Result.unauthorized(e.getMessage());
        }
    }
}