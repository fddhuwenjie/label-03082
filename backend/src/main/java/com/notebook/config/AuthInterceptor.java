package com.notebook.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.notebook.common.Result;
import com.notebook.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class AuthInterceptor implements HandlerInterceptor {
    
    private final AuthService authService;
    private final ObjectMapper objectMapper = new ObjectMapper();
    
    public AuthInterceptor(AuthService authService) {
        this.authService = authService;
    }
    
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        
        String token = request.getHeader("Authorization");
        if (token == null || !token.startsWith("Bearer ")) {
            sendUnauthorized(response, "请先登录");
            return false;
        }
        
        String realToken = token.substring(7);
        var user = authService.getCurrentUser(realToken);
        if (user == null) {
            sendUnauthorized(response, "登录已过期，请重新登录");
            return false;
        }
        
        request.setAttribute("currentUser", user);
        return true;
    }
    
    private void sendUnauthorized(HttpServletResponse response, String message) throws Exception {
        response.setStatus(200);
        response.setContentType("application/json;charset=UTF-8");
        Result<?> result = Result.error(401, message);
        response.getWriter().write(objectMapper.writeValueAsString(result));
    }
}
