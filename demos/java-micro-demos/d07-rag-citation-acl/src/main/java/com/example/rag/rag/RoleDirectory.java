package com.example.rag.rag;

import com.example.rag.support.BizException;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 演示用角色目录：每个角色能看哪些「部门域」的片段。
 * 生产里这张表通常来自 RBAC + 数据权限配置，检索前必须把范围翻译成过滤条件。
 */
@Component
public class RoleDirectory {

    public record Role(String id, String label, List<String> scopes, String description) {
    }

    private final Map<String, Role> roles = new LinkedHashMap<>();

    public RoleDirectory() {
        roles.put("dev", new Role("dev", "研发工程师", List.of(Corpus.PUBLIC, Corpus.TECH),
                "能看公共制度与研发规范，看不到财务域文档"));
        roles.put("finance", new Role("finance", "财务专员", List.of(Corpus.PUBLIC, Corpus.FINANCE),
                "能看公共制度与财务制度，看不到研发域文档"));
        roles.put("guest", new Role("guest", "外包 / 访客", List.of(Corpus.PUBLIC),
                "只能看公共制度，研发与财务域全部拒绝"));
    }

    public Role get(String id) {
        Role role = roles.get(id == null ? "" : id.trim());
        if (role == null) {
            throw new BizException(400, "BAD_ROLE", "未知角色：" + id + "（可选 dev / finance / guest）");
        }
        return role;
    }

    public List<Role> all() {
        return List.copyOf(roles.values());
    }

    /** 课堂预设使用公开的主题规则，判断权限时无需读取任何受限文档。 */
    public boolean deniesTopic(Role role, String query) {
        String topic = query.replaceAll("\\s+", "");
        boolean finance = topic.contains("差旅住宿") || topic.contains("差旅报销")
                || topic.contains("价税合计") || topic.contains("费用审批权限");
        boolean tech = topic.contains("生产发布") || topic.contains("发布窗口") || topic.contains("接口鉴权规范");
        return (finance && !role.scopes().contains(Corpus.FINANCE))
                || (tech && !role.scopes().contains(Corpus.TECH));
    }
}
