package com.lzq.travel.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * 启动完成横幅。
 * 定时任务每 60 秒会打一轮日志，容易把 Tomcat started / Started Application 那两行顶走，
 * 导致误以为服务没起来。这里在应用完全就绪后补一条固定格式的提示，翻到哪一屏都能认出启动成功。
 */
@Component
public class StartupBanner implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(StartupBanner.class);

    @Value("${server.port:8080}")
    private int port;

    @Override
    public void run(ApplicationArguments args) {
        String base = "http://localhost:" + port;
        log.info("""

                ============================================================
                  旅游攻略分享平台 · 后端启动完成
                ------------------------------------------------------------
                  接口地址   {}/api
                  健康检查   {}/api/ping
                  前端地址   http://localhost:5173
                  演示账号   demo / 123456        管理后台   admin / 123456
                ------------------------------------------------------------
                  看到本横幅说明服务已就绪，关闭窗口请按 Ctrl+F2 或点红色停止按钮
                ============================================================
                """, base, base);
    }
}
