package com.textanalysis.service;

import com.textanalysis.entity.SysUser;
import com.textanalysis.mapper.SysUserMapper;
import com.textanalysis.util.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final SysUserMapper sysUserMapper;
    private final JwtUtil jwtUtil;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public Map<String, Object> login(String username, String password) {
        SysUser user = sysUserMapper.findByUsername(username);
        if (user == null || !passwordEncoder.matches(password, user.getPassword())) {
            throw new RuntimeException("用户名或密码错误");
        }
        String token = jwtUtil.generateToken(user.getId(), user.getUsername(), user.getRole());
        Map<String, Object> result = new HashMap<>();
        result.put("token", token);
        result.put("userId", user.getId());
        result.put("username", user.getUsername());
        result.put("nickname", safeDisplayName(user));
        result.put("role", user.getRole());
        return result;
    }

    public Map<String, Object> getUserInfo(Long userId) {
        SysUser user = sysUserMapper.findById(userId);
        if (user == null) {
            throw new RuntimeException("用户不存在");
        }
        Map<String, Object> result = new HashMap<>();
        result.put("userId", user.getId());
        result.put("username", user.getUsername());
        result.put("nickname", safeDisplayName(user));
        result.put("role", user.getRole());
        return result;
    }

    private String safeDisplayName(SysUser user) {
        String fallback = "admin".equals(user.getUsername()) ? "系统管理员" : user.getUsername();
        String nickname = user.getNickname();
        if (nickname == null || nickname.isBlank()) {
            return fallback;
        }
        if (nickname.matches("[\\p{IsHan}A-Za-z0-9_\\-\\s]+")) {
            return nickname;
        }
        return fallback;
    }
}
