package com.example.cache.service;

import com.example.cache.support.BizException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 商品数据源：缓存的所有内容都来自这张表，缓存失效时「回源」就是调用这里 */
@Service
public class ProductService {

    private static final List<Object[]> SEED = List.of(
            new Object[]{1L, "无线耳机 SKU-1001", 299},
            new Object[]{2L, "机械键盘 SKU-1002", 499},
            new Object[]{3L, "4K 显示器 SKU-1003", 1299},
            new Object[]{4L, "人体工学椅 SKU-1004", 899});

    private final JdbcTemplate jdbc;

    public ProductService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public record Product(long id, String name, int price) {
    }

    public Product findById(long id) {
        List<Product> rows = jdbc.query("SELECT id, name, price FROM product WHERE id = ?",
                (rs, i) -> new Product(rs.getLong("id"), rs.getString("name"), rs.getInt("price")), id);
        return rows.isEmpty() ? null : rows.get(0);
    }

    /** 模拟一次慢查询：让 100 个线程同时回源时，连接池压力在耗时上看得到 */
    public Product findByIdSlow(long id) {
        sleep(35);
        return findById(id);
    }

    public List<Product> list() {
        return jdbc.query("SELECT id, name, price FROM product ORDER BY id",
                (rs, i) -> new Product(rs.getLong("id"), rs.getString("name"), rs.getInt("price")));
    }

    public void updatePrice(long id, int price) {
        int rows = jdbc.update("UPDATE product SET price = ?, version = version + 1 WHERE id = ?", price, id);
        if (rows == 0) {
            throw new BizException(404, "PRODUCT_NOT_FOUND", "商品不存在：" + id);
        }
    }

    public int price(long id) {
        Product product = findById(id);
        if (product == null) {
            throw new BizException(404, "PRODUCT_NOT_FOUND", "商品不存在：" + id);
        }
        return product.price();
    }

    @Transactional
    public void reset() {
        jdbc.update("DELETE FROM product");
        for (Object[] p : SEED) {
            jdbc.update("INSERT INTO product (id, name, price, version) VALUES (?, ?, ?, 0)", p);
        }
    }

    public Map<String, Object> resetResult() {
        reset();
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("products", list().size());
        return body;
    }

    private static void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
