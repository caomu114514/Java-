package com.finance.service.impl;

import com.finance.common.BusinessException;
import com.finance.dto.LoginRequest;
import com.finance.dto.RegisterRequest;
import com.finance.entity.User;
import com.finance.mapper.UserMapper;
import com.finance.service.AuthService;
import com.finance.utils.JwtUtil;
import com.finance.vo.LoginVO;
import com.finance.vo.UserVO;
import org.springframework.stereotype.Service;

/**
 * 用户注册与登录业务逻辑实现类
 *
 * <p>说明：为了与 sql/init.sql 中预置的明文测试账号（admin / 123456、demo / 123456）直接匹配调试，
 * 当前密码采用明文比对；后续如需加强安全性，可在此处替换为 BCryptPasswordEncoder 加密比对。
 */
@Service
public class AuthServiceImpl implements AuthService {

    private final UserMapper userMapper;
    private final JwtUtil jwtUtil;

    public AuthServiceImpl(UserMapper userMapper, JwtUtil jwtUtil) {
        this.userMapper = userMapper;
        this.jwtUtil = jwtUtil;
    }

    @Override
    public LoginVO register(RegisterRequest request) {
        String username = request.getUsername().trim();
        if (userMapper.findByUsername(username) != null) {
            throw new BusinessException("用户名「" + username + "」已被注册，请更换");
        }

        User user = new User();
        user.setUsername(username);
        user.setPassword(request.getPassword());
        user.setNickname(request.getNickname().trim());
        userMapper.insert(user);

        // 注册成功后直接签发 Token，方便 Postman 紧接着验证业务接口
        String token = jwtUtil.createToken(user.getId(), user.getUsername());
        return new LoginVO(token, new UserVO(user.getId(), user.getUsername(), user.getNickname()));
    }

    @Override
    public LoginVO login(LoginRequest request) {
        String username = request.getUsername().trim();
        User user = userMapper.findByUsername(username);
        if (user == null || !user.getPassword().equals(request.getPassword())) {
            throw new BusinessException("用户名或密码错误");
        }

        String token = jwtUtil.createToken(user.getId(), user.getUsername());
        return new LoginVO(token, new UserVO(user.getId(), user.getUsername(), user.getNickname()));
    }

    @Override
    public UserVO getCurrentUser(Long userId) {
        if (userId == null) {
            throw new BusinessException("未获取到当前登录用户");
        }
        User user = userMapper.findById(userId);
        if (user == null) {
            throw new BusinessException("用户不存在");
        }
        return new UserVO(user.getId(), user.getUsername(), user.getNickname());
    }
}
