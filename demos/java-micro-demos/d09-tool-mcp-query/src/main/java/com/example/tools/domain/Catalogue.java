package com.example.tools.domain;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 演示用「业务库」：只读的订单 / 库存 / 审批单三张表，全部在内存里。
 * 现实项目里这里换成 MyBatis-Plus 查询；对 MCP 工具来说，差别只是「数据从哪来」。
 */
@Component
public class Catalogue {

    public record Order(String id, String status, String buyer, BigDecimal amount) {
    }

    public record Stock(String sku, String name, int available, int reserved) {
    }

    public record Approval(String id, String type, String applicant, String status, BigDecimal amount) {
    }

    private final Map<String, Order> orders = new LinkedHashMap<>();
    private final Map<String, Stock> stocks = new LinkedHashMap<>();
    private final Map<String, Approval> approvals = new LinkedHashMap<>();

    public Catalogue() {
        reset();
    }

    /** 真实复位：把三张表恢复成种子数据，并清掉运行期写入的所有记录。 */
    public void reset() {
        orders.clear();
        stocks.clear();
        approvals.clear();
        orders.put("A1001", new Order("A1001", "CREATED", "张小满", new BigDecimal("128.00")));
        orders.put("A1002", new Order("A1002", "PAID", "李澈", new BigDecimal("980.00")));
        orders.put("A1003", new Order("A1003", "REFUNDING", "王蕾", new BigDecimal("46.50")));
        stocks.put("SKU-1", new Stock("SKU-1", "机械键盘 87 键", 12, 3));
        stocks.put("SKU-2", new Stock("SKU-2", "静音鼠标", 0, 0));
        stocks.put("SKU-3", new Stock("SKU-3", "27 寸显示器", 5, 5));
        approvals.put("AP-9001", new Approval("AP-9001", "差旅报销", "王蕾", "PENDING", new BigDecimal("2360.00")));
        approvals.put("AP-9002", new Approval("AP-9002", "年假申请", "李澈", "APPROVED", BigDecimal.ZERO));
        approvals.put("AP-9003", new Approval("AP-9003", "采购申请", "张小满", "REJECTED", new BigDecimal("15000.00")));
    }

    public Order order(String id) {
        return orders.get(id);
    }

    public Stock stock(String sku) {
        return stocks.get(sku);
    }

    public Approval approval(String id) {
        return approvals.get(id);
    }

    public int orderCount() {
        return orders.size();
    }

    public int stockCount() {
        return stocks.size();
    }

    public int approvalCount() {
        return approvals.size();
    }
}
