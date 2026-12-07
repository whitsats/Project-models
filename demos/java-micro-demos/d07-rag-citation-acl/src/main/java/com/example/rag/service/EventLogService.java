package com.example.rag.service;

import org.springframework.stereotype.Service;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 演示用事件时间线：最近 120 条，页面底部按时间倒序展示。 */
@Service
public class EventLogService {

    private static final int MAX = 120;
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("HH:mm:ss.SSS");

    private final Deque<Map<String, Object>> events = new ArrayDeque<>();

    public void record(String kind, String result, String detail) {
        Map<String, Object> ev = new LinkedHashMap<>();
        ev.put("time", LocalTime.now().format(FMT));
        ev.put("kind", kind);
        ev.put("result", result);
        ev.put("detail", detail);
        synchronized (events) {
            events.addFirst(ev);
            while (events.size() > MAX) {
                events.removeLast();
            }
        }
    }

    public List<Map<String, Object>> recent(int limit) {
        int n = Math.max(1, Math.min(limit, MAX));
        synchronized (events) {
            List<Map<String, Object>> list = new ArrayList<>(events);
            return list.size() <= n ? list : list.subList(0, n);
        }
    }

    public void clear() {
        synchronized (events) {
            events.clear();
        }
    }
}
