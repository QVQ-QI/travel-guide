package com.lzq.travel.dto;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
@Data
public class LoginDTO {
    @NotBlank(message="账号不能为空") private String username;
    @NotBlank(message="密码不能为空") private String password;
    private String captcha;
    private String captchaKey;
    private boolean remember;
}
