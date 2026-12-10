package com.lzq.travel.dto;
import jakarta.validation.constraints.*;
import lombok.Data;
@Data
public class RegisterDTO {
    @NotBlank(message="账号不能为空") @Size(min=3,max=30,message="账号长度3-30位") private String username;
    @NotBlank(message="密码不能为空") @Size(min=6,max=30,message="密码长度6-30位") private String password;
    @NotBlank(message="手机号不能为空") @Pattern(regexp="1[3-9]\\d{9}",message="手机号格式不正确") private String phone;
    private String nickname;
    private String email;
}
