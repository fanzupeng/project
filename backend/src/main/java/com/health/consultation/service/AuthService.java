package com.health.consultation.service;

import com.health.consultation.domain.dto.LoginDTO;
import com.health.consultation.domain.dto.RegisterDTO;
import com.health.consultation.domain.entity.User;
import com.health.consultation.domain.vo.LoginVO;

/**
 * 认证服务
 */
public interface AuthService {

    LoginVO register(RegisterDTO dto);

    LoginVO login(LoginDTO dto);

    /** 游客登录：发放游客身份令牌（无需密码） */
    LoginVO guestLogin();

    User getById(Long id);
}
