package cn.studyflow;

import cn.studyflow.health.mapper.HealthMapper;
import jakarta.validation.Valid;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import jakarta.validation.constraints.NotBlank;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.context.annotation.Import;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** 用 Mapper 替身覆盖正常、失败和参数校验分支，真实 MySQL 需要另行验证。 */
@SpringBootTest
@ActiveProfiles("test")
@Import({HealthTest.ValidationProbe.class, HealthTest.TestKeys.class})
class HealthTest {
    /** 使用临时密钥构建完整安全链，单元测试不依赖个人配置。 */
    @TestConfiguration
    static class TestKeys {
        @Bean
        KeyPair signingKeys() throws Exception {
            var generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(3072);
            return generator.generateKeyPair();
        }
    }

    @MockitoBean
    HealthMapper mapper;

    private final MockMvc mvc;

    @Autowired
    HealthTest(WebApplicationContext context) {
        mvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    @Test
    void respondsWhenDatabaseIsReady() throws Exception {
        when(mapper.ping()).thenReturn(1);
        mvc.perform(get("/api/v1/health")).andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.status").value("UP"))
                .andExpect(jsonPath("$.requestId").isNotEmpty());
    }

    @Test
    void hidesConnectionDetails() throws Exception {
        when(mapper.ping()).thenThrow(new DataAccessResourceFailureException("internal-detail"));
        mvc.perform(get("/api/v1/health")).andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("DATABASE_UNAVAILABLE"))
                .andExpect(content().string(not(containsString("internal-detail"))));
    }

    /** 仅测试上下文包含此端点，验证 @Valid 能实际拦截空白值。 */
    @RestController
    static class ValidationProbe {
        record Input(@NotBlank String name) {}

        @PostMapping("/test/validation")
        void check(@RequestBody @Valid Input input) {}
    }

    @Test
    void validatesRequestBody() throws Exception {
        mvc.perform(post("/test/validation").contentType("application/json").content("{\"name\":\"  \"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fieldErrors.name").exists());
    }

    @Test
    void rejectsMalformedJson() throws Exception {
        mvc.perform(post("/test/validation").contentType("application/json").content("{"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("INVALID_INPUT"));
    }
}
