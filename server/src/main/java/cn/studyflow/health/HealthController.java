package cn.studyflow.health;

import cn.studyflow.common.ApiResponse;
import cn.studyflow.health.mapper.HealthMapper;
import java.util.Map;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** @RestController 将健康状态序列化为 JSON，不向调用方公开连接参数。 */
@RestController
public class HealthController {
    private final HealthMapper mapper;

    HealthController(HealthMapper mapper) {
        this.mapper = mapper;
    }

    /**
     * @return 仅在数据库查询成功时返回 UP
     * @throws org.springframework.dao.DataAccessException 查询失败时交由统一异常处理器转换
     */
    @GetMapping("/api/v1/health")
    public ApiResponse<Map<String, String>> health() {
        if (mapper.ping() != 1) {
            throw new DataAccessResourceFailureException("数据库探测结果异常");
        }
        return ApiResponse.ok(Map.of("status", "UP"));
    }
}
