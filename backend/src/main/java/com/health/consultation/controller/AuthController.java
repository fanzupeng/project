package com.health.consultation.controller;

import com.health.consultation.common.Result;
import com.health.consultation.common.utils.UserContext;
import com.health.consultation.domain.dto.LoginDTO;
import com.health.consultation.domain.dto.RegisterDTO;
import com.health.consultation.domain.entity.User;
import com.health.consultation.domain.vo.LoginVO;
import com.health.consultation.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 认证接口
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register")
    public Result<LoginVO> register(@Valid @RequestBody RegisterDTO dto) {
        return Result.success(authService.register(dto));
    }

    @PostMapping("/login")
    public Result<LoginVO> login(@Valid @RequestBody LoginDTO dto) {
        return Result.success(authService.login(dto));
    }

    /** 游客登录：无需账号密码，直接发放游客身份令牌 */
    @PostMapping("/guest")
    public Result<LoginVO> guest() {
        return Result.success(authService.guestLogin());
    }

    @GetMapping("/me")
    public Result<User> me() {
        return Result.success(authService.getById(UserContext.getUserId()));
    }
}
