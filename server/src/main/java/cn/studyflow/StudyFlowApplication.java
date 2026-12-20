package cn.studyflow;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** 学序启动入口。@SpringBootApplication 从当前根包扫描组件并启用自动配置。 */
@SpringBootApplication
public class StudyFlowApplication {
    /**
     * 创建应用上下文并启动内嵌 HTTP 服务，启动过程不执行数据库迁移。
     * @param args Spring Boot 命令行配置参数，禁止传入口令
     */
    public static void main(String[] args) {
        SpringApplication.run(StudyFlowApplication.class, args);
    }
}
