package cn.studyflow.focus;

/** 仅在测试中显式导入，移动专注时间不会改变 JWT 和数据库系统时钟。 */
@org.springframework.context.annotation.Primary
public class TestClock extends FocusClock {
    private volatile long now=java.time.Instant.parse("2026-12-31T15:50:00Z").toEpochMilli();
    @Override long millis() { return now; }

    /** @param minutes 模拟经过的分钟数 */
    public void advance(int minutes) { now+=minutes*60_000L; }
}
