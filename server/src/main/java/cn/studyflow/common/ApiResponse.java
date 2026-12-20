package cn.studyflow.common;

import java.util.Map;
import java.util.UUID;

/**
 * 统一响应。请求标识用于关联错误日志，响应不包含原始异常或输入值。
 * @param <T> 对外公开的数据类型
 * @param success 请求是否成功
 * @param data 成功数据，失败时为空
 * @param message 面向用户的提示
 * @param requestId 本次请求的跟踪标识
 * @param code 失败时的稳定错误码
 * @param fieldErrors 字段名及校验提示
 */
public record ApiResponse<T>(boolean success, T data, String message, String requestId,
                             String code, Map<String, String> fieldErrors) {
    /**
     * 封装成功数据。
     * @param data 已筛选的响应内容
     * @param <T> 数据类型
     * @return 成功响应
     */
    public static <T> ApiResponse<T> ok(T data) {
        return new ApiResponse<>(true, data, "成功", UUID.randomUUID().toString(), null, Map.of());
    }

    /**
     * 封装错误信息，调用方仍需设置相应 HTTP 状态。
     * @param code 错误码
     * @param message 脱敏提示
     * @param fields 校验失败的字段
     * @return 不含业务数据的错误响应
     */
    public static ApiResponse<Void> error(String code, String message, Map<String, String> fields) {
        return new ApiResponse<>(false, null, message, UUID.randomUUID().toString(), code, fields);
    }
}
