package cn.studyflow.identity;

import org.apache.ibatis.annotations.*;

/** 只操作已有 app_user 表。参数通过预编译绑定，不拼接用户输入。 */
@Mapper
public interface UserMapper {
    String COLUMNS = "id, username, nickname, email, avatar_key, role, enabled, version, ";

    /**
     * 按唯一登录名查询，未注册返回 null。
     * @param name 去除首尾空格的登录名
     * @return 账号或 null
     */
    @Select("SELECT " + COLUMNS + "password_hash FROM app_user WHERE username=#{name}")
    User byName(String name);

    /**
     * 仅由已核验的身份或服务内部标识定位账号。
     * @param id 服务端账号标识
     * @return 不含口令编码的账号或 null
     */
    @Select("SELECT " + COLUMNS + "NULL AS password_hash FROM app_user WHERE id=#{id}")
    User byId(long id);

    /**
     * 在事务中先锁账号再锁会话，防止刷新和停用的检查与写入交错。
     * @param id 待锁定账号标识
     * @return 锁内最新账号或 null
     */
    @Select("SELECT " + COLUMNS + "password_hash FROM app_user WHERE id=#{id} FOR UPDATE")
    User lock(long id);

    /**
     * 新账号昵称取用户名。角色由可信调用方指定，最终唯一性由数据库保证。
     * @param name 用户名
     * @param email 邮箱
     * @param hash 已编码的口令
     * @param role 服务端决定的平台角色
     * @throws org.springframework.dao.DuplicateKeyException 用户名并发冲突
     */
    @Insert("""
        INSERT INTO app_user(username,nickname,email,password_hash,role)
        VALUES(#{name},#{name},#{email},#{hash},#{role})
        """)
    void insert(@Param("name") String name, @Param("email") String email,
                @Param("hash") String hash, @Param("role") User.Role role);
}
