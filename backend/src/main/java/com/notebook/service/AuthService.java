package com.notebook.service;

import com.notebook.dto.LoginDTO;
import com.notebook.entity.User;
import com.notebook.mapper.UserMapper;
import org.springframework.stereotype.Service;
import org.springframework.util.DigestUtils;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Service
public class AuthService {
    
    private final UserMapper userMapper;
    
    private static final Map<String, User> tokenStore = new HashMap<>();
    
    public AuthService(UserMapper userMapper) {
        this.userMapper = userMapper;
    }
    
    public Map<String, Object> login(LoginDTO dto) {
        User user = userMapper.findByUsername(dto.getUsername());
        if (user == null) {
            throw new IllegalArgumentException("用户名或密码错误");
        }
        
        String encryptedPassword = encryptPassword(dto.getPassword());
        if (!encryptedPassword.equals(user.getPassword())) {
            throw new IllegalArgumentException("用户名或密码错误");
        }
        
        String token = UUID.randomUUID().toString().replace("-", "");
        tokenStore.put(token, user);
        
        Map<String, Object> result = new HashMap<>();
        result.put("token", token);
        result.put("user", Map.of(
            "id", user.getId(),
            "username", user.getUsername(),
            "nickname", user.getNickname()
        ));
        
        return result;
    }
    
    public void logout(String token) {
        tokenStore.remove(token);
    }
    
    public User getCurrentUser(String token) {
        return tokenStore.get(token);
    }
    
    public static String encryptPassword(String password) {
        String salted = "notebook_salt_" + password + "_2026";
        return DigestUtils.md5DigestAsHex(salted.getBytes(StandardCharsets.UTF_8));
    }
}
