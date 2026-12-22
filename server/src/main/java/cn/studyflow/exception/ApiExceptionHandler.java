package cn.studyflow.exception;

import cn.studyflow.common.ApiResponse;
import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** @RestControllerAdvice 集中转换控制器异常，防止 SQL、连接地址和请求正文进入响应。 */
@RestControllerAdvice
public class ApiExceptionHandler {
    private static final Logger LOG = LoggerFactory.getLogger(ApiExceptionHandler.class);

    /** 校验失败只返回字段名和固定提示，避免回显密码等输入值。 */
    @ExceptionHandler
    ResponseEntity<ApiResponse<Void>> invalid(MethodArgumentNotValidException error) {
        Map<String, String> fields = new LinkedHashMap<>();
        error.getFieldErrors().forEach(field -> fields.putIfAbsent(field.getField(), "输入不符合要求"));
        return ResponseEntity.badRequest().body(ApiResponse.error("INVALID_INPUT", "参数校验失败", fields));
    }

    /** 无法解析的 JSON 不应被归类为服务器故障。 */
    @ExceptionHandler
    ResponseEntity<ApiResponse<Void>> malformed(HttpMessageNotReadableException error) {
        return ResponseEntity.badRequest().body(ApiResponse.error("INVALID_INPUT", "请求格式错误", Map.of()));
    }

    /** 仅登录口令验证通过后提示停用，不返回用户信息或令牌。 */
    @ExceptionHandler
    ResponseEntity<ApiResponse<Void>> disabled(DisabledException error) {
        return failure(401, "ACCOUNT_DISABLED", "账号已停用，请联系管理员", error);
    }

    /** 其他凭据错误和无效会话不暴露账号状态。 */
    @ExceptionHandler
    ResponseEntity<ApiResponse<Void>> authentication(AuthenticationException error) {
        return failure(401, "SESSION_INVALID", "认证失败，请重新登录", error);
    }

    /** 仅返回任务模块预定义的业务提示。 */
    @ExceptionHandler
    ResponseEntity<ApiResponse<Void>> task(cn.studyflow.task.TaskError error) {
        return failure(error.status, error.code, error.getMessage(), error);
    }

    /** 数据库唯一约束处理注册并发；禁止直接把底层数据库错误返回给用户。 */
    @ExceptionHandler
    ResponseEntity<ApiResponse<Void>> duplicate(DuplicateKeyException error) {
        return failure(409, "DUPLICATE", "名称已存在", error);
    }

    /** 数据源不可用时拒绝报告健康，日志仅记录异常类型用于排查。 */
    @ExceptionHandler
    ResponseEntity<ApiResponse<Void>> database(DataAccessException error) {
        return failure(503, "DATABASE_UNAVAILABLE", "数据库暂不可用", error);
    }

    /** 页面刷新可能中断头像下载。响应流已不可用，再写 JSON 会触发二次转换异常。 */
    @ExceptionHandler(org.springframework.web.context.request.async.AsyncRequestNotUsableException.class)
    void disconnected() {
        LOG.debug("客户端响应流已关闭，停止写入");
    }

    /** 保留框架提供的路由、请求方法等状态码，其他未知异常统一返回 500。 */
    @ExceptionHandler
    ResponseEntity<ApiResponse<Void>> unexpected(Exception error) {
        if (error instanceof ErrorResponse response && response.getStatusCode().is4xxClientError()) {
            int status = response.getStatusCode().value();
            return failure(status, status == 404 ? "NOT_FOUND" : "INVALID_INPUT", "请求无法处理", error);
        }
        return failure(500, "INTERNAL_ERROR", "服务暂不可用", error);
    }

    private ResponseEntity<ApiResponse<Void>> failure(int status, String code, String message, Exception error) {
        ApiResponse<Void> body = ApiResponse.error(code, message, Map.of());
        LOG.warn("请求失败 requestId={} code={} type={}", body.requestId(), code, error.getClass().getSimpleName());
        return ResponseEntity.status(status).body(body);
    }
}
