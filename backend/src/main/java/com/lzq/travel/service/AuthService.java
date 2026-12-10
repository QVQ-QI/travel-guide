package com.lzq.travel.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lzq.travel.common.BusinessException;
import com.lzq.travel.dto.LoginDTO;
import com.lzq.travel.dto.RegisterDTO;
import com.lzq.travel.entity.Role;
import com.lzq.travel.entity.User;
import com.lzq.travel.entity.UserRole;
import com.lzq.travel.mapper.RoleMapper;
import com.lzq.travel.mapper.UserMapper;
import com.lzq.travel.mapper.UserRoleMapper;
import com.lzq.travel.security.JwtUtil;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Service
public class AuthService {
    @Autowired private UserMapper userMapper;
    @Autowired private RoleMapper roleMapper;
    @Autowired private UserRoleMapper userRoleMapper;
    @Autowired private JwtUtil jwtUtil;
    @Autowired private HttpSession session;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    /** 登录：验证码 + 账号密码 + 状态校验 + JWT */
    public Map<String,Object> login(LoginDTO dto) {
        String code = (String) session.getAttribute("captcha");
        if (code != null && (dto.getCaptcha() == null || !code.equalsIgnoreCase(dto.getCaptcha())))
            throw new BusinessException("验证码错误");
        session.removeAttribute("captcha");

        User user = userMapper.selectOne(new LambdaQueryWrapper<User>().eq(User::getUsername, dto.getUsername()));
        if (user == null) throw new BusinessException("账号或密码错误");
        if (user.getStatus() == null || user.getStatus() != 1) throw new BusinessException("账号已被禁用，请联系管理员");
        if (!encoder.matches(dto.getPassword(), user.getPassword())) throw new BusinessException("账号或密码错误");

        user.setLastLoginTime(LocalDateTime.now());
        userMapper.updateById(user);

        UserRole ur = userRoleMapper.selectOne(new LambdaQueryWrapper<UserRole>().eq(UserRole::getUserId, user.getId()));
        String roleCode = "USER";
        if (ur != null) {
            Role role = roleMapper.selectById(ur.getRoleId());
            if (role != null && role.getStatus() == 1) roleCode = role.getRoleCode();
        }
        String token = jwtUtil.generate(user.getId(), user.getUsername(), roleCode);
        user.setPassword(null);
        Map<String,Object> result = new HashMap<>();
        result.put("token", token);
        result.put("user", user);
        result.put("role", roleCode);
        return result;
    }

    /** 注册：唯一性 + 密码规则 + 默认 USER 角色 */
    @Transactional
    public Long register(RegisterDTO dto) {
        if (userMapper.selectOne(new LambdaQueryWrapper<User>().eq(User::getUsername, dto.getUsername())) != null)
            throw new BusinessException("账号已存在");
        if (userMapper.selectOne(new LambdaQueryWrapper<User>().eq(User::getPhone, dto.getPhone())) != null)
            throw new BusinessException("手机号已被注册");
        // email 上有唯一索引，空串会被当成真实值参与唯一性校验 -> 统一转 null，
        // 否则第二个不填邮箱的用户注册时必然撞 uk_email。
        String email = dto.getEmail() == null || dto.getEmail().isBlank() ? null : dto.getEmail().trim();
        if (email != null && userMapper.selectOne(new LambdaQueryWrapper<User>().eq(User::getEmail, email)) != null)
            throw new BusinessException("邮箱已被注册");
        User u = new User();
        u.setUsername(dto.getUsername());
        u.setPassword(encoder.encode(dto.getPassword()));
        u.setPhone(dto.getPhone());
        u.setNickname(dto.getNickname() == null || dto.getNickname().isBlank()
                ? dto.getUsername() : dto.getNickname().trim());
        u.setEmail(email);
        u.setStatus(1);
        userMapper.insert(u);
        userRoleMapper.insert(new UserRole(null, u.getId(), 1L));
        return u.getId();
    }

    /** 修改密码 */
    public void changePassword(Long userId, String oldPwd, String newPwd) {
        User u = userMapper.selectById(userId);
        if (u == null) throw new BusinessException("用户不存在");
        if (!encoder.matches(oldPwd, u.getPassword())) throw new BusinessException("原密码错误");
        if (newPwd == null || newPwd.length() < 6) throw new BusinessException("新密码至少6位");
        u.setPassword(encoder.encode(newPwd));
        u.setUpdateTime(LocalDateTime.now());
        userMapper.updateById(u);
    }
}
