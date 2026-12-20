package cn.studyflow.identity;

import cn.studyflow.identity.AuthModels.Registration;
import jakarta.validation.Validator;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * 仅显式同时指定 local 和 bootstrap-admin 才加载。没有 HTTP 入口。
 * 账号已存在时直接停止，绝不覆盖、重置或将同名学习者提升为管理员。
 */
@Component
@Profile("local & bootstrap-admin")
class LocalAdminBootstrap implements ApplicationRunner {
    private final UserMapper users;
    private final PasswordEncoder passwords;
    private final Validator validator;
    private final Environment environment;

    LocalAdminBootstrap(UserMapper users, PasswordEncoder passwords, Validator validator, Environment environment) {
        this.users = users;
        this.passwords = passwords;
        this.validator = validator;
        this.environment = environment;
    }

    /**
     * 使用本机私有配置创建一个 ADMIN，沿用注册校验和口令编码。
     * @param args 不从命令行读取密码
     * @throws IllegalStateException 本机配置缺失、不合法或用户名冲突
     */
    @Override
    public void run(ApplicationArguments args) {
        var input = new Registration(environment.getProperty("SF_ADMIN_USERNAME"),
                environment.getProperty("SF_ADMIN_EMAIL"), environment.getProperty("SF_ADMIN_PASSWORD"), null);
        if (!validator.validate(input).isEmpty() || users.byName(input.username()) != null) {
            throw new IllegalStateException("管理员配置无效或用户名已存在，未修改任何账号");
        }
        users.insert(input.username(), input.email(), passwords.encode(input.password()), User.Role.ADMIN);
    }
}
