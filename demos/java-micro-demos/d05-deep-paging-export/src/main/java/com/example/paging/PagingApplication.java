package com.example.paging;

import com.example.paging.service.QueryService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

/**
 * D5 深分页、索引失效与异步流式导出（对应讲义 M7）。
 * 启动：mvn -f demos/java-micro-demos/pom.xml -pl d05-deep-paging-export spring-boot:run
 * 演示页：http://127.0.0.1:18085/
 */
@SpringBootApplication
public class PagingApplication {

    private static final Logger log = LoggerFactory.getLogger(PagingApplication.class);

    public static void main(String[] args) {
        SpringApplication.run(PagingApplication.class, args);
    }

    /** 仅 H2 内存库且开关打开时灌入大表；外接 MySQL 绝不自动清表 */
    @Bean
    ApplicationRunner initDemoData(QueryService queryService,
                                   @Value("${spring.datasource.url:}") String jdbcUrl,
                                   @Value("${demo.seed-on-startup:true}") boolean seedOnStartup) {
        return args -> {
            if (seedOnStartup && jdbcUrl.startsWith("jdbc:h2:mem:")) {
                long start = System.currentTimeMillis();
                int seeded = queryService.reseed();
                log.info("演示数据就绪：{} 行，耗时 {} ms", seeded, System.currentTimeMillis() - start);
            } else {
                queryService.acceptExistingData();
                log.info("跳过启动自动清表重置（当前数据源非 H2 内存库或已关闭 demo.seed-on-startup）；如需灌入演示数据请手动调用 POST /api/reset");
            }
        };
    }
}
