package com.example.cache;

import com.example.cache.service.ProductService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

/**
 * D4 缓存三件套 + 双写一致性（对应讲义 M6）。
 * 启动：mvn -f demos/java-micro-demos/pom.xml -pl d04-redis-consistency spring-boot:run
 * 演示页：http://127.0.0.1:18084/
 */
@SpringBootApplication
public class CacheApplication {

    private static final Logger log = LoggerFactory.getLogger(CacheApplication.class);

    public static void main(String[] args) {
        SpringApplication.run(CacheApplication.class, args);
    }

    /** 仅 H2 内存库且开关打开时重建种子商品；外接 MySQL 不自动清表 */
    @Bean
    ApplicationRunner initDemoData(ProductService productService,
                                   @Value("${spring.datasource.url:}") String jdbcUrl,
                                   @Value("${demo.seed-on-startup:true}") boolean seedOnStartup) {
        return args -> {
            if (seedOnStartup && jdbcUrl.startsWith("jdbc:h2:")) {
                productService.reset();
            } else {
                log.info("跳过启动自动清表重置（当前数据源非 H2 内存库或已关闭 demo.seed-on-startup）；如需灌入演示数据请手动调用 POST /api/reset");
            }
        };
    }
}
