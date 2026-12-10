package com.lzq.travel.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("user")
public class User {
      @TableId(type = IdType.AUTO)
private Long id; // ID
    private String username; // 登录账号
    private String password; // 密码
    private String nickname; // 昵称
    private String avatar; // 头像
    private String phone; // 手机号
    private String email; // 邮箱
    private Integer gender; // 性别
    private LocalDate birthday; // 生日
    private String signature; // 签名
    private Integer followerCount; // 粉丝数（冗余计数，关注/取关时同步维护）
    private Integer followingCount; // 关注数
    private Integer status; // 状态
    private LocalDateTime createTime; // 创建时间
    private LocalDateTime updateTime; // 更新时间
    private LocalDateTime lastLoginTime; // 最后登录
}
