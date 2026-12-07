package com.example.inventory;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * D2 库存扣减防超卖微 Demo（对应讲义 M4）。
 * 启动：mvn -f demos/java-micro-demos/pom.xml -pl d02-inventory-oversell spring-boot:run
 * 演示页：http://127.0.0.1:18082/
 */
@SpringBootApplication
public class InventoryOversellApplication {

    public static void main(String[] args) {
        SpringApplication.run(InventoryOversellApplication.class, args);
    }
}
