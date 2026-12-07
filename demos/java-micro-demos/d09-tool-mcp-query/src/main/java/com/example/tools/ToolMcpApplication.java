package com.example.tools;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * D9 入口：Tool Calling（模型选工具）+ 最小 MCP 服务（tools/list、tools/call）。
 * 单进程零外部依赖即可启动：默认离线 Mock 决策器，不联网、不产生费用。
 */
@SpringBootApplication
public class ToolMcpApplication {

    public static void main(String[] args) {
        SpringApplication.run(ToolMcpApplication.class, args);
    }
}
