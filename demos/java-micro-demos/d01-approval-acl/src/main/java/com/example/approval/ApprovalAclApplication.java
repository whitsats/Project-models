package com.example.approval;

import com.example.approval.service.ApprovalService;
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

    public static void main(String[] args) {
        SpringApplication.run(ApprovalAclApplication.class, args);
    }

    /** 启动即把数据重置成可复现的演示态（5 个组织账号，3 个可切换登录 + 4 张单据 + 1 条 RESET 审计），保证课堂每次开局一致 */
    @Bean
    ApplicationRunner initDemoData(ApprovalService approvalService) {
        return args -> approvalService.reset();
    }
}
