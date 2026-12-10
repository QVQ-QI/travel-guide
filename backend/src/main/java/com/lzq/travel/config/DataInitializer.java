package com.lzq.travel.config;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lzq.travel.entity.User;
import com.lzq.travel.entity.UserRole;
import com.lzq.travel.mapper.UserMapper;
import com.lzq.travel.mapper.UserRoleMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class DataInitializer implements CommandLineRunner {
    @Autowired private UserMapper userMapper;
    @Autowired private UserRoleMapper userRoleMapper;

    @Override
    public void run(String... args) {
        BCryptPasswordEncoder enc = new BCryptPasswordEncoder();
        create("admin", "123456", "管理员", "13800000000", 2L, enc);
        create("demo", "123456", "演示用户", "13900000000", 1L, enc);
    }

    private void create(String username, String password, String nickname, String phone, Long roleId, BCryptPasswordEncoder enc) {
        if (userMapper.selectOne(new LambdaQueryWrapper<User>().eq(User::getUsername, username)) != null) return;
        User u = new User();
        u.setUsername(username); u.setPassword(enc.encode(password));
        u.setNickname(nickname); u.setPhone(phone); u.setEmail(username + "@example.com");
        u.setStatus(1);
        userMapper.insert(u);
        userRoleMapper.insert(new UserRole(null, u.getId(), roleId));
        System.out.println(">>> 初始化账号 " + username + " / " + password);
    }
}
