package com.finance.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Spring MVC Web 全局配置类（CORS 跨域资源共享配置）
 *
 * <p>【类定位与作用】：
 * 前后端分离架构中，前端运行在 {@code http://localhost:5375}，后端运行在 {@code http://localhost:8081}。
 * 虽然开发阶段前端 Vite 配置了 {@code /api} 反向代理，但如果前端直接请求后端完整地址、或者部署到不同端口时，
 * 浏览器的“同源策略”会拦截跨域请求。本配置类用于告诉浏览器：允许跨域访问后端所有 {@code /api/**} 接口。
 *
 * <p>【关联类】：
 * 被 Spring Boot 启动类 {@link com.finance.PersonalFinanceApplication} 自动扫描加载，对
 * {@link com.finance.controller.StatsController}、{@link com.finance.controller.TransactionController}、
 * {@link com.finance.controller.CategoryController} 三个控制器的所有接口统一生效。
 */
@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    /**
     * 注册全局跨域（CORS）放行规则。
     *
     * <p>【调用时机】：Spring MVC 容器初始化时由框架自动调用一次。
     *
     * @param registry Spring 提供的跨域规则注册器
     */
    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**") // 对所有以 /api/ 开头的后端接口生效
                .allowedOriginPatterns("*") // 允许任意前端域名/端口发起请求
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS") // 允许的 HTTP 请求方式（含预检请求 OPTIONS）
                .allowedHeaders("*") // 允许前端携带任意请求头（如 Content-Type: application/json）
                .maxAge(3600); // 浏览器缓存跨域预检结果 3600 秒（1小时内无需重复发 OPTIONS 预检请求）
    }
}
