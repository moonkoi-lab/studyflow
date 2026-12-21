package cn.studyflow.task;

import java.util.*;
import java.nio.charset.StandardCharsets;
import static cn.studyflow.task.TaskError.invalid;

/** 写入请求字段读取器。用字段存在性区分 PATCH 未传（保留）和显式 null（清空）。 */
public record TaskInput(Map<String,Object> fields) {
    /** 限制可写字段，拒绝夹带角色和所有者等字段。
     * @param keys 本次操作允许的键
     * @throws TaskError 请求包含其他键
     */
    public void only(String... keys) {
        if (!Set.of(keys).containsAll(fields.keySet())) throw invalid();
    }
    /** @param key 字段名
     * @return 是否显式提供，包含显式 null
     */
    public boolean has(String key) { return fields.containsKey(key); }
    /** @param key 非口令文本字段
     * @return 去两端空白后的值，允许 null
     * @throws TaskError 类型不符或超出 TEXT 字节数
     */
    public String text(String key) {
        Object value = fields.get(key);
        if (value == null) return null;
        if (!(value instanceof String s) || s.getBytes(StandardCharsets.UTF_8).length > 65535) throw invalid();
        return s.strip();
    }
    /** @param key 必填字段
     * @param max 长度上限
     * @return 去两端空白后的值
     * @throws TaskError 缺失、空白或过长
     */
    public String required(String key, int max) {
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
    /** 比较锁内当前版本，避免基于过期草稿覆盖新数据。
     * @param header 请求的 If-Match
     * @param version 当前版本
     * @throws TaskError 缺失时 428，过期时 409
     */
    public static void checkVersion(String header, int version) {
        if (header == null) throw new TaskError(428,"PRECONDITION_REQUIRED","请携带记录版本");
        if (!header.equals("\"" + version + "\""))
            throw TaskError.conflict("VERSION_CONFLICT","数据已更新，请刷新后重试");
    }
}
