package com.lzq.travel.controller;

import cn.hutool.captcha.CaptchaUtil;
import cn.hutool.captcha.LineCaptcha;
import com.lzq.travel.common.BusinessException;
import com.lzq.travel.common.Result;
import com.lzq.travel.dto.LoginDTO;
import com.lzq.travel.dto.RegisterDTO;
import com.lzq.travel.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Base64;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    @Autowired private AuthService authService;

    /** 图形验证码 */
    @GetMapping("/captcha")
    public Result<Map<String,Object>> captcha(HttpServletRequest req) {
        LineCaptcha captcha = CaptchaUtil.createLineCaptcha(120, 40, 4, 40);
        HttpSession session = req.getSession();
        session.setAttribute("captcha", captcha.getCode());
        String base64 = "data:image/png;base64," + Base64.getEncoder().encodeToString(captcha.getImageBytes());
        return Result.ok(Map.of("image", base64, "key", session.getId()));
    }

    @PostMapping("/login")
    public Result<Map<String,Object>> login(@Valid @RequestBody LoginDTO dto) {
        return Result.ok(authService.login(dto));
    }

    @PostMapping("/register")
    public Result<Long> register(@Valid @RequestBody RegisterDTO dto) {
        return Result.ok(authService.register(dto));
    }

    // 修改密码见 UserController /api/user/password，必须携带 JWT，
    // 用户身份从 AuthContext 获取，禁止由前端传入 userId。
}
