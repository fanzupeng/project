package com.health.consultation.domain.vo;

import com.health.consultation.domain.entity.User;
import lombok.Builder;
import lombok.Data;

/**
 * 登录返回
 */
@Data
@Builder
public class LoginVO {

    private String token;

    private User user;
}
