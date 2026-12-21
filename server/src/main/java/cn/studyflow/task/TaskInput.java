package cn.studyflow.task;

import java.util.*;
import java.nio.charset.StandardCharsets;
import static cn.studyflow.task.TaskError.invalid;

/** 任务写入 DTO。用字段存在性区分 PATCH 未传（保留）和显式 null（清空）。 */
record TaskInput(Map<String,Object> fields) {
    void only(String... keys) {
        if (!Set.of(keys).containsAll(fields.keySet())) throw invalid();
    }
    boolean has(String key) { return fields.containsKey(key); }
    String text(String key) {
        Object value = fields.get(key);
        if (value == null) return null;
        if (!(value instanceof String s) || s.getBytes(StandardCharsets.UTF_8).length > 65535) throw invalid();
        return s.strip();
    }
    String required(String key, int max) {
        String s = text(key);
        if (s == null || s.isBlank() || s.length() > max) throw invalid();
        return s;
    }
    boolean flag(String key) {
        if (fields.get(key) instanceof Boolean b) return b;
        throw invalid();
    }
    int percent() {
        if (fields.get("progress") instanceof Integer n && n >= 0 && n <= 100) return n;
        throw invalid();
    }
    Long id(String key) {
        String s = text(key);
        return s == null ? null : parseId(s);
    }
    static long parseId(String s) {
        if (!s.matches("[1-9][0-9]{0,18}")) throw invalid();
        try { return Long.parseLong(s); }
        catch (NumberFormatException e) { throw invalid(); }
    }
    List<?> array(String key) {
        if (fields.get(key) instanceof List<?> values) return values;
        throw invalid();
    }
    static TaskInput step(Object value) {
        if (!(value instanceof Map<?,?> map)) throw invalid();
        var fields = new HashMap<String,Object>();
        map.forEach((k,v) -> fields.put(k.toString(),v));
        var row = new TaskInput(fields);
        row.only("id","title","done");
        return row;
    }
    static void checkVersion(String header, int version) {
        if (header == null) throw new TaskError(428,"PRECONDITION_REQUIRED","请携带记录版本");
        if (!header.equals("\"" + version + "\""))
            throw TaskError.conflict("VERSION_CONFLICT","数据已更新，请刷新后重试");
    }
}
