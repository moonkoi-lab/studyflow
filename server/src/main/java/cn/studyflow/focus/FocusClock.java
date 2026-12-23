package cn.studyflow.focus;

import org.springframework.stereotype.Component;

/** 生产只读取系统时间，独立测试上下文可以替换时间来源。 */
@Component
class FocusClock {
    long millis() { return System.currentTimeMillis(); }
}
