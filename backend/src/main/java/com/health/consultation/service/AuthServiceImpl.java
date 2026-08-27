package com.health.consultation.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.health.consultation.common.ResultCode;
import com.health.consultation.common.exception.BusinessException;
import com.health.consultation.common.utils.JwtUtils;
import com.health.consultation.domain.dto.LoginDTO;
import com.health.consultation.domain.dto.RegisterDTO;
import com.health.consultation.domain.entity.User;
import com.health.consultation.domain.vo.LoginVO;
import com.health.consultation.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * 认证服务实现
 */
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtils jwtUtils;

    @Override
    public LoginVO register(RegisterDTO dto) {
        Long exists = userMapper.selectCount(
                new LambdaQueryWrapper<User>().eq(User::getUsername, dto.getUsername()));
        if (exists != null && exists > 0) {
            throw new BusinessException("用户名已存在");
        }
        User user = new User();
        user.setUsername(dto.getUsername());
        user.setPassword(passwordEncoder.encode(dto.getPassword()));
        user.setNickname(dto.getNickname() == null ? dto.getUsername() : dto.getNickname());
        user.setPhone(dto.getPhone());
        user.setRole(0);
        user.setStatus(1);
        user.setCreateTime(LocalDateTime.now());
        user.setUpdateTime(LocalDateTime.now());
        userMapper.insert(user);
        return buildLoginVO(user);
    }

    @Override
    public LoginVO login(LoginDTO dto) {
        User user = userMapper.selectOne(
                new LambdaQueryWrapper<User>().eq(User::getUsername, dto.getUsername()));
        if (user == null || !passwordEncoder.matches(dto.getPassword(), user.getPassword())) {
            throw new BusinessException("用户名或密码错误");
        }
        if (user.getStatus() != null && user.getStatus() == 0) {
            throw new BusinessException("账号已被禁用");
        }
        return buildLoginVO(user);
    }

    @Override
    public LoginVO guestLogin() {
        User guest = userMapper.selectOne(
                new LambdaQueryWrapper<User>().eq(User::getUsername, "guest"));
        if (guest == null) {
            // 防御性兜底：游客账号被删除时自动重建
            guest = new User();
            guest.setUsername("guest");
            guest.setPassword(passwordEncoder.encode("guest"));
            guest.setNickname("游客");
            guest.setRole(0);
            guest.setStatus(1);
            guest.setCreateTime(LocalDateTime.now());
            guest.setUpdateTime(LocalDateTime.now());
            userMapper.insert(guest);
        }
        return buildLoginVO(guest);
    }

    @Override
    public User getById(Long id) {
        User user = userMapper.selectById(id);
        if (user == null) {
            throw new BusinessException(ResultCode.NOT_FOUND);
        }
        return user;
    }

    private LoginVO buildLoginVO(User user) {
        String token = jwtUtils.createToken(user.getId(), user.getUsername());
        return LoginVO.builder().token(token).user(user).build();
    }
}
