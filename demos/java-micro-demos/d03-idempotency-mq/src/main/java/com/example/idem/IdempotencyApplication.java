package com.example.idem;

import com.example.idem.service.IdempotencyService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

/**
 * D3 接口幂等 + MQ 重投消费幂等 + 异步任务状态机 + T+1 对账（对应讲义 M5）。
 * 启动：mvn -f demos/java-micro-demos/pom.xml -pl d03-idempotency-mq spring-boot:run
 * 演示页：http://127.0.0.1:18083/
 */
@SpringBootApplication
public class IdempotencyApplication {

    private static final Logger log = LoggerFactory.getLogger(IdempotencyApplication.class);

    public static void main(String[] args) {
        SpringApplication.run(IdempotencyApplication.class, args);
    }

    /** 仅在 H2 内存库且开关打开时启动灌数；外接 MySQL 绝不自动清表 */
    @Bean
    ApplicationRunner initDemoData(IdempotencyService idempotencyService,
                                   @Value("${spring.datasource.url:}") String jdbcUrl,
                                   @Value("${demo.seed-on-startup:true}") boolean seedOnStartup) {
        return args -> {
            if (seedOnStartup && jdbcUrl.startsWith("jdbc:h2:")) {
                idempotencyService.reset();
            } else {
                log.info("跳过启动自动清表重置（当前数据源非 H2 内存库或已关闭 demo.seed-on-startup）；如需灌入演示数据请手动调用 POST /api/reset");
            }
        };
    }
}
