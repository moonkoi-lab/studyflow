package cn.studyflow.task;

/** 业务异常继承 RuntimeException，跨表更新中任何校验失败均回滚。 */
public class TaskError extends RuntimeException {
    public final int status;
    public final String code;

    TaskError(int status, String code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }
    static TaskError invalid() { return new TaskError(400,"INVALID_INPUT","请检查任务内容、日期和参数格式"); }
    static TaskError missing() { return new TaskError(404,"NOT_FOUND","记录不存在或不可访问"); }
    static TaskError conflict(String code, String message) { return new TaskError(409,code,message); }
}
