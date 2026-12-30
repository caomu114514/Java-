package com.finance.service;

import com.finance.dto.LoginRequest;
import com.finance.dto.RegisterRequest;
import com.finance.vo.LoginVO;
import com.finance.vo.UserVO;

/**
 * 用户注册、登录与当前登录态查询业务接口
 */
public interface AuthService {

    LoginVO register(RegisterRequest request);

    LoginVO login(LoginRequest request);

    UserVO getCurrentUser(Long userId);
}
