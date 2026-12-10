package com.lzq.travel.security;

import com.lzq.travel.common.BusinessException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class AuthInterceptor implements HandlerInterceptor {
    @Autowired private JwtUtil jwtUtil;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) return true;
        if (!(handler instanceof HandlerMethod hm)) return true;

        String token = request.getHeader("Authorization");
        if (token == null || token.isBlank()) throw new BusinessException(401, "请先登录");
        if (token.startsWith("Bearer ")) token = token.substring(7);
        try {
            var claims = jwtUtil.parse(token);
            Long userId = ((Number) claims.get("userId")).longValue();
            String username = (String) claims.get("username");
            String role = (String) claims.get("role");
            AuthContext.set(userId, username, role);

            RequireRole ann = hm.getMethodAnnotation(RequireRole.class);
            if (ann == null) ann = hm.getBeanType().getAnnotation(RequireRole.class);
            if (ann != null && "ADMIN".equals(ann.value()) && !"ADMIN".equals(role))
                throw new BusinessException(403, "无管理员权限");
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw new BusinessException(401, "登录已失效，请重新登录");
        }
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest req, HttpServletResponse res, Object handler, Exception ex) {
        AuthContext.clear();
    }
}
