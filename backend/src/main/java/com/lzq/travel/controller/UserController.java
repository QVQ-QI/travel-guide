package com.lzq.travel.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lzq.travel.common.BusinessException;
import com.lzq.travel.common.Result;
import com.lzq.travel.entity.Role;
import com.lzq.travel.entity.User;
import com.lzq.travel.entity.UserRole;
import com.lzq.travel.mapper.RoleMapper;
import com.lzq.travel.mapper.UserMapper;
import com.lzq.travel.mapper.UserRoleMapper;
import com.lzq.travel.security.AuthContext;
import com.lzq.travel.security.RequireRole;
import com.lzq.travel.service.AuthService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.*;

@RestController
@RequestMapping("/api/user")
public class UserController {
    @Autowired private UserMapper userMapper;
    @Autowired private UserRoleMapper userRoleMapper;
    @Autowired private RoleMapper roleMapper;
    @Autowired private AuthService authService;

    @GetMapping("/profile")
    public Result<User> profile() {
        User u = userMapper.selectById(AuthContext.getUserId());
        if (u == null) throw new BusinessException("用户不存在");
        u.setPassword(null);
        return Result.ok(u);
    }

    @PutMapping("/profile")
    public Result<?> updateProfile(@RequestBody User body) {
        User u = userMapper.selectById(AuthContext.getUserId());
        u.setNickname(body.getNickname()); u.setAvatar(body.getAvatar());
        u.setGender(body.getGender()); u.setBirthday(body.getBirthday());
        u.setSignature(body.getSignature()); u.setEmail(body.getEmail());
        u.setUpdateTime(LocalDateTime.now());
        userMapper.updateById(u);
        return Result.ok();
    }

    @PostMapping("/password")
    public Result<?> password(@RequestParam String oldPassword, @RequestParam String newPassword) {
        authService.changePassword(AuthContext.getUserId(), oldPassword, newPassword);
        return Result.ok();
    }

    @GetMapping("/role")
    public Result<String> role() { return Result.ok(AuthContext.getRole()); }

    /** 后台：用户列表 */
    @RequireRole("ADMIN")
    @GetMapping("/admin/list")
    public Result<List<Map<String,Object>>> adminUsers(String keyword) {
        var qw = new LambdaQueryWrapper<User>();
        if (keyword != null && !keyword.isBlank()) qw.like(User::getUsername, keyword).or().like(User::getNickname, keyword);
        qw.orderByDesc(User::getCreateTime);
        List<Map<String,Object>> list = new ArrayList<>();
        for (User u : userMapper.selectList(qw)) {
            Map<String,Object> m = new HashMap<>();
            m.put("id", u.getId()); m.put("username", u.getUsername()); m.put("nickname", u.getNickname());
            m.put("phone", u.getPhone()); m.put("email", u.getEmail()); m.put("status", u.getStatus());
            m.put("createTime", u.getCreateTime()); m.put("lastLoginTime", u.getLastLoginTime());
            UserRole ur = userRoleMapper.selectOne(new LambdaQueryWrapper<UserRole>().eq(UserRole::getUserId, u.getId()));
            Role r = ur == null ? null : roleMapper.selectById(ur.getRoleId());
            m.put("roleCode", r == null ? "USER" : r.getRoleCode());
            list.add(m);
        }
        return Result.ok(list);
    }

    /** 后台：封禁/解封 */
    @RequireRole("ADMIN")
    @PutMapping("/admin/status")
    public Result<?> status(@RequestParam Long id, @RequestParam Integer status) {
        User u = userMapper.selectById(id);
        if (u == null) throw new BusinessException("用户不存在");
        u.setStatus(status); userMapper.updateById(u);
        return Result.ok();
    }

    /** 后台：分配角色 */
    @RequireRole("ADMIN")
    @PutMapping("/admin/role")
    public Result<?> assignRole(@RequestParam Long userId, @RequestParam String roleCode) {
        Role role = roleMapper.selectOne(new LambdaQueryWrapper<Role>().eq(Role::getRoleCode, roleCode));
        if (role == null) throw new BusinessException("角色不存在");
        userRoleMapper.delete(new LambdaQueryWrapper<UserRole>().eq(UserRole::getUserId, userId));
        userRoleMapper.insert(new UserRole(null, userId, role.getId()));
        return Result.ok();
    }
}
