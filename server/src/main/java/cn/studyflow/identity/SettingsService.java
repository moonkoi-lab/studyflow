package cn.studyflow.identity;

import cn.studyflow.task.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.crypto.password.PasswordEncoder;
import static cn.studyflow.identity.AuthModels.Profile;

/** 资料变更统一锁账号、核对版本，避免管理端与本人同时保存时互相覆盖。 */
@Service
class SettingsService {
    private final UserMapper users;
    private final SessionMapper sessions;
    private final PasswordEncoder encoder;
    private final AvatarFiles files;

    SettingsService(UserMapper users,SessionMapper sessions,PasswordEncoder encoder,AvatarFiles files) {
        this.users=users;
        this.sessions=sessions;
        this.encoder=encoder;
        this.files=files;
    }

    private User lock(long id,String version) {
        var user=users.lock(id);
        if (user==null || !user.enabled()) throw TaskError.missing();
        TaskInput.checkVersion(version,user.version());
        return user;
    }

    /** 空缺字段沿用数据库值。禁止通过请求指定用户名、角色或头像路径。 */
    @Transactional
    Profile save(long id,String version,String name,String email,byte[] image) {
        User old=lock(id,version);
        String key=image==null ? old.avatarKey() : files.save(image,old.avatarKey());
        users.profile(id,name==null ? old.nickname():name,email==null ? old.email():email,key);
        return Profile.from(users.byId(id));
    }

    /** 使用认证模块相同的编码器，更新与撤销所有会话必须一起成功。 */
    @Transactional
    void password(long id,String version,String current,String next) {
        User user=lock(id,version);
        if (!encoder.matches(current,user.passwordHash()))
            throw new TaskError(400,"CURRENT_PASSWORD","当前密码错误");
        users.password(id,encoder.encode(next));
        sessions.revokeAll(id);
    }

    byte[] avatar(String key) {
        if (!users.referenced(key)) throw TaskError.missing();
        return files.read(key);
    }
}
