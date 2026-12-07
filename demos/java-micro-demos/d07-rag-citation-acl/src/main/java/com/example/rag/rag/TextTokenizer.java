package com.example.rag.rag;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 中文检索的分词兜底：不引第三方分词器，用「英文按词 + 中文按二元字组」。
 * 例：「差旅报销」→ 差旅 / 旅报 / 报销。二元字组对短查询足够稳，也解释了为什么 BM25 能命中同义片段。
 */
public final class TextTokenizer {

    private static final Set<String> STOP = Set.of("的", "了", "是", "在", "有", "和", "与", "及", "吗", "呢", "怎么", "什么", "多少");

    private TextTokenizer() {
    }

    public static List<String> tokenize(String text) {
        List<String> out = new ArrayList<>();
        if (text == null || text.isBlank()) {
            return out;
        }
        String lower = text.toLowerCase();
        StringBuilder ascii = new StringBuilder();
        List<String> cjk = new ArrayList<>();
        for (int i = 0; i < lower.length(); i++) {
            char c = lower.charAt(i);
            if (c >= 0x4e00 && c <= 0x9fff) {
                if (ascii.length() > 0) {
                    addAscii(out, ascii.toString());
                    ascii.setLength(0);
                }
                cjk.add(String.valueOf(c));
            } else if (Character.isLetterOrDigit(c)) {
                ascii.append(c);
            } else {
                if (ascii.length() > 0) {
                    addAscii(out, ascii.toString());
                    ascii.setLength(0);
                }
                if (!cjk.isEmpty()) {
                    addCjk(out, cjk);
                    cjk.clear();
                }
            }
        }
        if (ascii.length() > 0) {
            addAscii(out, ascii.toString());
        }
        if (!cjk.isEmpty()) {
            addCjk(out, cjk);
        }
        return new ArrayList<>(new LinkedHashSet<>(out));
    }

    private static void addAscii(List<String> out, String word) {
        if (word.length() > 1 && !STOP.contains(word)) {
            out.add(word);
        }
    }

    private static void addCjk(List<String> out, List<String> chars) {
        if (chars.size() == 1) {
            String one = chars.get(0);
            if (!STOP.contains(one)) {
                out.add(one);
            }
            return;
        }
        for (int i = 0; i + 1 < chars.size(); i++) {
            out.add(chars.get(i) + chars.get(i + 1));
        }
    }
}
