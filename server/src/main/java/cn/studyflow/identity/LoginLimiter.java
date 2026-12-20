package cn.studyflow.identity;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import org.springframework.stereotype.Component;

/** 单机固定窗口，按实际连接地址限频，不接受客户端伪造的转发地址。 */
@Component
class LoginLimiter {
    private final Map<String, Integer> attempts = new HashMap<>();
    private long minute;

    /** 在昂贵的密码运算前占用名额，限制并发尝试和地址表的内存上限。 */
    synchronized boolean acquire(String address) {
        long window = Instant.now().getEpochSecond() / 60;
        if (minute != window) {
            minute = window;
            attempts.clear();
        }
        if (!attempts.containsKey(address) && attempts.size() >= 10000) return false;
        if (attempts.getOrDefault(address, 0) >= 20) return false;
        attempts.merge(address, 1, Integer::sum);
        return true;
    }
}
