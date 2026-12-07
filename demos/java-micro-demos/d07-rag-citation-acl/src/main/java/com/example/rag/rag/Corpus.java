package com.example.rag.rag;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 内置企业语料：7 个知识片段，分属财务（FINANCE）、研发（TECH）、公共（PUBLIC）三个权限域。
 * 真实项目里这些片段来自文档解析 + 切分 + 入库；这里把「已切好的块」直接内置，聚焦检索与权限逻辑。
 */
@Component
public class Corpus {

    public static final String FINANCE = "FINANCE";
    public static final String TECH = "TECH";
    public static final String PUBLIC = "PUBLIC";

    private final List<Chunk> chunks = List.of(
            chunk("FIN-01#1", "FIN-01", "差旅报销标准", FINANCE,
                    "差旅报销标准：一线城市住宿上限 600 元/晚，二线城市 450 元/晚；餐补每日 120 元。"
                            + "超出标准部分需部门负责人审批，报销时须附出差审批单与发票原件。"),
            chunk("FIN-02#1", "FIN-02", "发票开具流程", FINANCE,
                    "发票开具流程：销售方在收款后 5 个工作日内开具增值税专用发票，发票号码为 20 位数字。"
                            + "价税合计超过 10 万元的发票需财务总监复核后才能交付客户。"),
            chunk("FIN-03#1", "FIN-03", "费用审批权限", FINANCE,
                    "费用审批权限：单笔金额 1 万元以下由部门经理审批；1 万元至 10 万元由财务负责人审批；"
                            + "超过 10 万元需总经理审批并附预算依据。同一事项不得拆单规避审批。"),
            chunk("TECH-01#1", "TECH-01", "生产发布规范", TECH,
                    "生产发布规范：每周二、周四 14:00-18:00 为发布窗口，其他时间需值班主管审批。"
                            + "发布前必须完成回归测试与灰度验证，回滚预案要写在发布单里，发布后观察 30 分钟核心指标。"),
            chunk("TECH-02#1", "TECH-02", "接口鉴权规范", TECH,
                    "接口鉴权规范：内部服务统一使用 JWT，有效期 2 小时；对外接口必须经过网关并校验签名。"
                            + "禁止在日志、异常堆栈和前端页面中打印 token 或密钥。"),
            chunk("PUB-01#1", "PUB-01", "考勤制度", PUBLIC,
                    "考勤制度：上班时间 9:30-18:30，允许弹性半小时；每月迟到累计超过 3 次扣发当月全勤奖，"
                            + "迟到超过 2 小时按事假半天计算。"),
            chunk("PUB-02#1", "PUB-02", "信息安全红线", PUBLIC,
                    "信息安全红线：客户数据禁止导出到个人设备；离职当天回收全部账号与权限；"
                            + "违规按等级记入绩效，造成泄露的移交合规部门处理。")
    );

    public List<Chunk> all() {
        return chunks;
    }

    /** 权限域过滤：这是「检索前」的动作，被过滤掉的片段根本不参与打分。 */
    public List<Chunk> visibleTo(List<String> scopes) {
        return chunks.stream().filter(c -> scopes.contains(c.dept())).collect(Collectors.toList());
    }

    private static Chunk chunk(String id, String docId, String title, String dept, String text) {
        return new Chunk(id, docId, title, dept, text, TextTokenizer.tokenize(title + " " + text));
    }
}
