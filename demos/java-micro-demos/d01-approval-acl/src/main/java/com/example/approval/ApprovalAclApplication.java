package com.example.approval;

import com.example.approval.service.ApprovalService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

/**
 * D1 审批状态机 + 三层权限 + 审计留痕微 Demo（对应讲义 M1 / M2 / M3）。
 * 启动：mvn -f demos/java-micro-demos/pom.xml -pl d01-approval-acl spring-boot:run
 * 演示页：http://127.0.0.1:18081/
 */
@SpringBootApplication
public class ApprovalAclApplication {

    private static final Logger log = LoggerFactory.getLogger(ApprovalAclApplication.class);

    public static void main(String[] args) {
        SpringApplication.run(ApprovalAclApplication.class, args);
    }

    /** 仅在 H2 内存库且开启开关时启动自动灌数（5 个组织账号，3 个可切换登录 + 4 张单据 + 1 条 RESET 审计）；外接 MySQL 绝不自动清表 */
    @Bean
    ApplicationRunner initDemoData(ApprovalService approvalService,
                                   @Value("${spring.datasource.url:}") String jdbcUrl,
                                   @Value("${demo.seed-on-startup:true}") boolean seedOnStartup) {
        return args -> {
            if (seedOnStartup && jdbcUrl.startsWith("jdbc:h2:")) {
                approvalService.reset();
            } else {
                log.info("跳过启动自动清表重置（当前数据源非 H2 内存库或已关闭 demo.seed-on-startup）；如需灌入演示数据请手动调用 POST /api/reset");
            }
        };
    }
}
