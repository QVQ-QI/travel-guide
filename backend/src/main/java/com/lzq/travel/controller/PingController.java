package com.lzq.travel.controller;

import com.lzq.travel.common.Result;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class PingController {
    @Value("${app.jwt.expiration}") private long expiration;

    @GetMapping("/api/ping")
    public Result<Map<String,Object>> ping() {
        return Result.ok(Map.of("status", "UP", "java", System.getProperty("java.version"),
                "name", "旅游攻略分享平台", "modules", 9));
    }

    @org.springframework.beans.factory.annotation.Autowired
    private javax.sql.DataSource dataSource;

    @GetMapping("/api/db-check")
    public Result<String> dbCheck() {
        try (var conn = dataSource.getConnection();
             var ps = conn.prepareStatement("SELECT COUNT(*) FROM user");
             var rs = ps.executeQuery()) {
            rs.next();
            return Result.ok("MySQL OK, users=" + rs.getInt(1));
        } catch (Exception e) {
            throw new com.lzq.travel.common.BusinessException("数据库查询失败: " + e.getMessage());
        }
    }
}
