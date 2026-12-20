package cn.studyflow.identity;

import com.fasterxml.jackson.annotation.JsonIgnore;

/**
 * app_user 查询实体，仅用于服务内部。组内身份不进入平台角色。
 * @param id 数据库标识
 * @param username 登录名
 * @param nickname 昵称
 * @param email 邮箱
 * @param avatarKey 头像存储键
 * @param role 平台角色
 * @param enabled 账号是否启用
 * @param version 乐观锁版本
 * @param passwordHash 编码后的验证材料，不允许序列化或记录
 */
public record User(long id, String username, String nickname, String email, String avatarKey,
                   Role role, boolean enabled, int version, @JsonIgnore String passwordHash) {
    /** 平台权限不接受 LEADER 或 MEMBER。 */
    public enum Role { LEARNER, ADMIN }
    /** 由 enabled 映射出的展示状态，不增加数据库字段。 */
    public enum Status { ENABLED, DISABLED }

    @Override
    public String toString() {
        return "User[id=" + id + "]";
    }
}
