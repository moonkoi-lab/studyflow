package cn.studyflow.identity;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** 单机限频不共享不同地址的配额。 */
class LoginLimiterTest {
    @Test
    void boundsAttemptsPerAddress() {
        var limiter = new LoginLimiter();
        for (int i = 0; i < 20; i++) assertTrue(limiter.acquire("client-a"));
        assertFalse(limiter.acquire("client-a"));
        assertTrue(limiter.acquire("client-b"));
    }
}
