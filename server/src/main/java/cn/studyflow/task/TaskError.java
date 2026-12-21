package cn.studyflow.task;

/** 业务异常继承 RuntimeException，跨表更新中任何校验失败均回滚。 */
public class TaskError extends RuntimeException {
    public final int status;
    public final String code;

    /** 创建可安全返回给客户端的错误，不传入 SQL、凭据或内部堆栈。
     * @param status HTTP 状态
     * @param code 业务码
     * @param message 公开提示
     */
    public TaskError(int status, String code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }
    /** @return 通用请求内容校验失败 */
    public static TaskError invalid() { return new TaskError(400,"INVALID_INPUT","请检查必填项和参数格式"); }
    /** @return 不区分资源缺失与不可见，避免泄露其他用户数据 */
    public static TaskError missing() { return new TaskError(404,"NOT_FOUND","记录不存在或不可访问"); }
    /** 状态冲突时交由客户端重新查询。
     * @param code 业务码
     * @param message 公开原因
     * @return HTTP 409 对应的异常
     */
    public static TaskError conflict(String code, String message) { return new TaskError(409,code,message); }
}
