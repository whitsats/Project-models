package com.example.approval.service;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * 状态机：所有合法流转只写在一张「转移表」里，业务代码查表，不写散落的 if/else。
 * 调整现有动作的合法流转只改这张表；新增独立动作（如「撤回」）仍需补齐对应入口与权限点。
 */
@Component
public class TicketStateMachine {

    public static final String PENDING = "PENDING";
    public static final String APPROVED = "APPROVED";
    public static final String REJECTED = "REJECTED";

    // #anchor:transition-table
    /** 一行 = 一条合法流转：走哪个事件、从哪个状态、到哪个状态 */
    public record Transition(String event, String from, String to) {
    }

    private static final List<Transition> TABLE = List.of(
            new Transition("APPROVE", PENDING, APPROVED),
            new Transition("REJECT", PENDING, REJECTED)
    // #/anchor:transition-table
    );

    private static final Map<String, String> STATUS_TEXT = Map.of(
            PENDING, "待审批", APPROVED, "已通过", REJECTED, "已驳回");

    // #anchor:check-transition
    /** 查表判断：这个事件能不能把 from 推到 to（终态没有任何出边，所以二次审批必然被拦） */
    public boolean canTransit(String event, String from, String to) {
        return TABLE.stream().anyMatch(t ->
                t.event().equals(event) && t.from().equals(from) && t.to().equals(to));
    }
    // #/anchor:check-transition

    /** 当前状态下这个事件允许去哪些状态，用于前端只亮合法按钮、以及判断终态 */
    public List<String> allowedTargets(String event, String from) {
        return TABLE.stream()
                .filter(t -> t.event().equals(event) && t.from().equals(from))
                .map(Transition::to)
                .toList();
    }

    // #anchor:terminal-state
    /** 终态 = 没有任何出边的状态（已通过 / 已驳回），进来就出不去 */
    public boolean isTerminal(String status) {
        return TABLE.stream().noneMatch(t -> t.from().equals(status));
    }
    // #/anchor:terminal-state

    public String text(String status) {
        return STATUS_TEXT.getOrDefault(status, status);
    }

    public List<Transition> table() {
        return TABLE;
    }

    public Map<String, String> statusText() {
        return STATUS_TEXT;
    }
}
