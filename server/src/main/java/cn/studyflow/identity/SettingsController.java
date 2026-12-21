package cn.studyflow.identity;

import cn.studyflow.common.ApiResponse;
import cn.studyflow.task.*;
import jakarta.validation.Validator;
import jakarta.validation.constraints.Email;
import java.util.Map;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

/** 只接受认证上下文中的账号，头像读取也由 Bearer 过滤链保护。 */
@RestController
@RequestMapping("/api/v1")
class SettingsController {
    private final SettingsService settings;
    private final AvatarFiles files;
    private final Validator validator;
    SettingsController(SettingsService settings,AvatarFiles files,Validator validator) {
        this.settings=settings;
        this.files=files;
        this.validator=validator;
    }

    record Address(@Email String value) {}

    @PatchMapping("/me")
    ApiResponse<?> edit(@AuthenticationPrincipal Jwt jwt,@RequestHeader(name="If-Match",required=false) String version,
                        @RequestBody Map<String,Object> fields) {
        var input=new TaskInput(fields);
        input.only("nickname","email");
        if (fields.isEmpty()) throw TaskError.invalid();
        String email=input.has("email") ? input.required("email",254) : null;
        if (!validator.validate(new Address(email)).isEmpty()) throw new TaskError(400,"EMAIL","邮箱格式不正确");
        return ApiResponse.ok(settings.save(Long.parseLong(jwt.getSubject()),version,
                input.has("nickname") ? input.required("nickname",64) : null,email,null));
    }

    @PutMapping("/me/avatar")
    ApiResponse<?> upload(@AuthenticationPrincipal Jwt jwt,@RequestHeader(name="If-Match",required=false) String version,
                          @RequestParam MultipartFile file) {
        return ApiResponse.ok(settings.save(Long.parseLong(jwt.getSubject()),version,null,null,files.encode(file)));
    }

    @GetMapping("/avatars/{key}")
    ResponseEntity<byte[]> avatar(@PathVariable String key) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).contentType(MediaType.IMAGE_PNG)
                .body(settings.avatar(key));
    }

    @PutMapping("/me/password")
    ApiResponse<?> password(@AuthenticationPrincipal Jwt jwt,@RequestHeader(name="If-Match",required=false) String version,
                            @RequestBody Map<String,String> body) {
        if (!body.keySet().equals(java.util.Set.of("currentPassword","newPassword","confirmPassword"))
                || body.values().stream().anyMatch(s -> s==null || s.isBlank())) throw TaskError.invalid();
        String next=body.get("newPassword");
        if (next.length()<8 || !next.equals(body.get("confirmPassword")))
            throw new TaskError(400,"PASSWORD","新密码至少 8 位且两次输入须一致");
        settings.password(Long.parseLong(jwt.getSubject()),version,body.get("currentPassword"),next);
        return ApiResponse.ok(null);
    }
}
