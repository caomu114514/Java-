package com.finance;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * 个人收支记账系统 —— Spring Boot 后端启动入口类
 *
 * <p>【类定位与作用】：
 * 整个 Java 后端程序的唯一入口。启动时会初始化 Spring 容器、内嵌 Tomcat 服务器（监听 8081 端口）、
 * HikariCP 数据库连接池以及 MyBatis 的所有 Mapper 动态代理对象。
 *
 * <p>【核心注解说明】：
 * 1. {@code @SpringBootApplication}：组合注解，开启自动配置，并自动扫描 {@code com.finance} 包及其所有子包下的
 *    {@code @RestController}（控制器）、{@code @Service}（业务类）、{@code @Configuration}（配置类）、{@code @RestControllerAdvice}（全局异常处理）。
 * 2. {@code @MapperScan("com.finance.mapper")}：告诉 MyBatis 去扫描 {@code com.finance.mapper} 包下的所有接口
 *    （即 {@link com.finance.mapper.CategoryMapper} 和 {@link com.finance.mapper.TransactionRecordMapper}），
 *    在内存中自动为这些接口生成数据库操作代理实现类，从而可以直接注入到 {@code ServiceImpl} 中调用。
 */
@ConfigurationPropertiesScan
@SpringBootApplication
@MapperScan("com.finance.mapper")
public class PersonalFinanceApplication {

    /**
     * Java 标准主方法：在 IDEA 中点击绿色运行按钮时执行此方法，启动整个后端服务。
     *
     * @param args 命令行启动参数
     */
    public static void main(String[] args) {
        SpringApplication.run(PersonalFinanceApplication.class, args);
    }
}
