package com.lzq.travel.config;

import com.lzq.travel.security.AuthInterceptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {
    @Autowired private AuthInterceptor authInterceptor;

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**")
                .allowedOriginPatterns("*")
                .allowedMethods("GET","POST","PUT","DELETE","OPTIONS")
                .allowedHeaders("*")
                .exposedHeaders("Authorization")
                .allowCredentials(true)
                .maxAge(3600);
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(authInterceptor)
                .addPathPatterns("/api/**")
                .excludePathPatterns(
                    "/api/auth/**", "/api/ping", "/api/db-check",
                    "/api/guide/list", "/api/guide/detail/**", "/api/guide/categories", "/api/guide/tags",
                    "/api/guide/tag/**",
                    // 评论列表是攻略详情页的公开内容，未登录也应可读；
                    // 发评论(POST /api/guide/comment)、删评论(DELETE /api/guide/comment/{id}) 仍需登录
                    "/api/guide/comments/**",
                    "/api/spot/list", "/api/spot/detail/**", "/api/destination/list", "/api/destination/detail/**",
                    // 景点评价是商品详情的一部分，未登录也要能看到；提交评价(POST /api/review/submit)仍需登录
                    "/api/review/spot/**",
                    // 作者主页与粉丝/关注列表是公开资料页，游客也能看（关注按钮才需要登录）
                    "/api/user/*/profile", "/api/user/*/relations",
                    "/api/search",
                    // 领券中心游客也能逛，领券(POST /api/coupon/receive/**)仍需登录
                    "/api/coupon/center",
                    "/api/product/list", "/api/product/detail/**",
                    "/uploads/**"
                );
    }
}
