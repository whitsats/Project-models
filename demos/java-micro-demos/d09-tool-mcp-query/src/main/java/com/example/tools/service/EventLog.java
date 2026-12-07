package com.example.tools.service;

import org.springframework.stereotype.Component;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 内存事件时间线：让页面能按顺序看到「谁在什么时候调了什么、被谁拦了」。 */
@Component
public class EventLog {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final int CAPACITY = 40;

    private final List<Map<String, Object>> events = new ArrayList<>();

    public synchronized void record(String type, String bizCode, String detail) {
        Map<String, Object> event = new LinkedHashMap<>();
        event.put("time", LocalTime.now().format(TIME));
        event.put("type", type);
        event.put("bizCode", bizCode);
        event.put("detail", detail);
        events.add(0, event);
        while (events.size() > CAPACITY) {
            events.remove(events.size() - 1);
        }
    }

    public synchronized List<Map<String, Object>> recent(int limit) {
        int size = Math.min(Math.max(limit, 1), events.size());
        return List.copyOf(events.subList(0, size));
    }

    public synchronized void clear() {
        events.clear();
    }

    public synchronized int size() {
        return events.size();
    }
}
