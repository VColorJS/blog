package com.example.blog.service;

import com.example.blog.common.BizException;
import com.example.blog.entity.User;
import com.example.blog.mapper.UserMapper;
import com.example.blog.vo.UserVO;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    public AuthService(UserMapper userMapper, PasswordEncoder passwordEncoder) {
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
    }

    public User authenticate(String email, String password) {
        User user = userMapper.findByEmail(email == null ? "" : email.trim());
        if (user == null || !passwordEncoder.matches(password, user.getPasswordHash())) {
            throw new BizException(401, "邮箱或密码错误");
        }
        return user;
    }

    public UserVO getUserVO(Long id) {
        User user = userMapper.selectById(id);
        if (user == null) {
            throw new BizException(401, "用户不存在");
        }
        return new UserVO(user.getId(), user.getEmail(), user.getName(), user.getRole());
    }

    @Transactional
    public void changePassword(Long userId, String currentPassword, String newPassword) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BizException(401, "用户不存在");
        }
        if (!passwordEncoder.matches(currentPassword, user.getPasswordHash())) {
            throw new BizException(400, "当前密码不正确");
        }
        if (passwordEncoder.matches(newPassword, user.getPasswordHash())) {
            throw new BizException(400, "新密码不能与当前密码相同");
        }
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        userMapper.updateById(user);
    }
}
