package com.example.ai.service;

import com.example.ai.gateway.ChatTurn;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 会话记忆：存全量历史，但「发给模型」的只有滑动窗口内的最近几轮。
 * 为什么不能全发：上下文越长越贵、越慢，还更容易被无关信息带偏。
 * Demo 用进程内 Map 演示语义；生产把同一份结构换到 Redis（热会话）+ MySQL（冷却归档）即可。
 */
@Service
public class MemoryService {

    /** 每个会话的全量历史；演示量级小，直接放内存。 */
    private final Map<String, List<ChatTurn>> sessions = new ConcurrentHashMap<>();

    public List<ChatTurn> history(String sessionId) {
        return List.copyOf(sessions.getOrDefault(sessionId, List.of()));
    }

    public void appendRound(String sessionId, ChatTurn user, ChatTurn assistant) {
        sessions.computeIfAbsent(sessionId, k -> Collections.synchronizedList(new ArrayList<>()))
                .addAll(List.of(user, assistant));
    }

    /**
     * 滑动窗口：只保留最近 windowSize 轮（1 轮 = 用户 + 助手两条）。
     * 这正是「多轮对话越聊越贵」的第一个止血点。
     */
// #anchor:memory
    // 滑动窗口：只保留最近 windowSize 轮（1 轮 = 用户 + 助手两条）
    public List<ChatTurn> window(String sessionId, int windowSize) {
        List<ChatTurn> all = history(sessionId);
        // 一轮对话在库里是两条：用户一条、助手一条，所以保留条数 = 轮数 × 2
        int keep = Math.max(1, windowSize) * 2;
        if (all.size() <= keep) {
            return all;                 // 还没超过窗口：全量携带
        }
        // 只取最后 keep 条：更早的历史不再发给模型，token 成本被钉死在上限
        return List.copyOf(all.subList(all.size() - keep, all.size()));
    }
// #/anchor:memory

    /** 被窗口丢掉的那部分，用来给页面展示「这次省了多少 token」。 */
    public List<ChatTurn> dropped(String sessionId, int windowSize) {
        List<ChatTurn> all = history(sessionId);
        int keep = Math.max(1, windowSize) * 2;
        if (all.size() <= keep) {
            return List.of();
        }
        return List.copyOf(all.subList(0, all.size() - keep));
    }

    /**
     * 摘要压缩：把被丢掉的历史压成一句话。
     * 真实项目交给模型生成摘要；Demo 用可复现的规则摘要，讲清「压缩后仍能带上关键约束」这件事。
     */
    public String compress(List<ChatTurn> dropped) {
        if (dropped.isEmpty()) {
            return "";
        }
        int userCount = (int) dropped.stream().filter(t -> "user".equals(t.role())).count();
        String firstUser = dropped.stream()
                .filter(t -> "user".equals(t.role()))
                .map(ChatTurn::content)
                .findFirst()
                .orElse("");
        String brief = firstUser.length() > 24 ? firstUser.substring(0, 24) + "…" : firstUser;
        return "早期对话摘要（已压缩 " + dropped.size() + " 条 / " + userCount + " 轮）：用户最初问的是「" + brief + "」，"
                + "后续讨论了实现步骤与边界，具体原文不再逐条携带。";
    }

    public void clear(String sessionId) {
        sessions.remove(sessionId);
    }

    public void clearAll() {
        sessions.clear();
    }

    public int sessionCount() {
        return sessions.size();
    }

    public Map<String, Object> stats(String sessionId, int windowSize) {
        List<ChatTurn> all = history(sessionId);
        List<ChatTurn> win = window(sessionId, windowSize);
        List<ChatTurn> dropped = dropped(sessionId, windowSize);
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("sessionId", sessionId);
        map.put("windowSize", windowSize);
        map.put("totalTurns", all.size());
        map.put("windowTurns", win.size());
        map.put("droppedTurns", dropped.size());
        map.put("fullTokens", Tokens.estimateTurns(all));
        map.put("windowTokens", Tokens.estimateTurns(win));
        map.put("compressedTokens", Tokens.estimateTurns(win) + Tokens.estimate(compress(dropped)));
        map.put("summary", compress(dropped));
        map.put("history", all.stream().map(MemoryService::view).toList());
        map.put("window", win.stream().map(MemoryService::view).toList());
        return map;
    }

    private static Map<String, Object> view(ChatTurn turn) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("role", turn.role());
        m.put("content", turn.content());
        m.put("tokens", Tokens.estimate(turn.content()));
        return m;
    }
}
