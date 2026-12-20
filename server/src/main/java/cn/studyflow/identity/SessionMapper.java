package cn.studyflow.identity;

import org.apache.ibatis.annotations.*;
import java.time.Instant;

/** auth_session 只存随机刷新凭据的摘要，过期判断同时约束访问与刷新。 */
@Mapper
public interface SessionMapper {
    /** 会话查询投影，不持有可直接使用的刷新凭据。 */
    record Row(long id, long userId, Instant expiresAt) {}

    /**
     * 创建会话，在同一事务内按唯一摘要读回自增标识。
     * @param uid 用户标识
     * @param digest 刷新摘要
     * @param deadline 绝对截止时刻
     */
    @Insert("INSERT INTO auth_session(user_id,refresh_digest,expires_at) VALUES(#{uid},#{digest},#{deadline})")
    void create(@Param("uid") long uid, @Param("digest") byte[] digest, @Param("deadline") Instant deadline);

    /**
     * 仅返回未撤销且未超过绝对期限的会话。
     * @param digest 待验证摘要
     * @return 有效会话或 null
     */
    @Select("""
        SELECT id,user_id,expires_at FROM auth_session
        WHERE refresh_digest=#{digest} AND revoked_at IS NULL AND expires_at>CURRENT_TIMESTAMP(3)
        """)
    Row find(byte[] digest);

    /**
     * 签名验证后仍检查用户与会话是否匹配，避免已退出令牌继续访问。
     * @param sid 会话标识
     * @param uid 用户标识
     * @return 匹配返回 1，否则为 0
     */
    @Select("""
        SELECT COUNT(*) FROM auth_session WHERE id=#{sid} AND user_id=#{uid}
        AND revoked_at IS NULL AND expires_at>CURRENT_TIMESTAMP(3)
        """)
    int active(@Param("sid") long sid, @Param("uid") long uid);

    /**
     * 条件更新保证并发刷新只有一个请求能消费旧凭据。返回更新行数，0 表示拒绝。
     * @param sid 会话标识
     * @param previous 旧摘要
     * @param next 新摘要
     * @return 受影响行数
     */
    @Update("""
        UPDATE auth_session SET refresh_digest=#{next},version=version+1
        WHERE id=#{sid} AND refresh_digest=#{previous}
        AND revoked_at IS NULL AND expires_at>CURRENT_TIMESTAMP(3)
        """)
    int rotate(@Param("sid") long sid, @Param("previous") byte[] previous, @Param("next") byte[] next);

    /**
     * 只撤销已认证的当前会话，保留其他设备。
     * @param sid 当前会话标识
     * @param uid 已认证用户标识
     */
    @Update("""
        UPDATE auth_session SET revoked_at=CURRENT_TIMESTAMP(3),version=version+1
        WHERE id=#{sid} AND user_id=#{uid} AND revoked_at IS NULL
        """)
    void revoke(@Param("sid") long sid, @Param("uid") long uid);

    /**
     * 账号停用后撤销全部会话，后续密码变更也应在同一事务调用。
     * @param uid 需要失效所有会话的账号
     */
    @Update("""
        UPDATE auth_session SET revoked_at=CURRENT_TIMESTAMP(3),version=version+1
        WHERE user_id=#{uid} AND revoked_at IS NULL
        """)
    void revokeAll(long uid);
}
