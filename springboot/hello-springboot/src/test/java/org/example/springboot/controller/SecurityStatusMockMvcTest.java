package org.example.springboot.controller;

import org.example.springboot.common.JsonCache;
import org.example.springboot.config.WebMvcConfig;
import org.example.springboot.dao.UserDao;
import org.example.springboot.interceptor.JwtInterceptor;
import org.example.springboot.mapper.DocumentMapper;
import org.example.springboot.util.JwtUtil;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(
            controllers = {UserController.class, DocumentController.class},
            properties = {
                    "jwt.secret=test-secret-key-for-jwt-only-0123456789abcdef",
                    "jwt.expire-minutes=120",
                    "app.upload-dir=target/test-uploads"
            }
    )
    @Import({WebMvcConfig.class, JwtInterceptor.class, JwtUtil.class})
    class SecurityStatusMockMvcTest {

        @Autowired
        private MockMvc mockMvc;

        @Autowired
        private JwtUtil jwtUtil;

        @MockitoBean
        private UserDao userDao;

        @MockitoBean
        private DocumentMapper documentMapper;

        @MockitoBean
        private JsonCache jsonCache;

        // 先在这里写一条测试：不带 Authorization 请求 GET /api/users
    @Test
        void  未登录访问用户列表返回401() throws Exception {
            mockMvc.perform(get("/api/users"))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.code").value(401));
        }
        // 用 MockMvc 断言 HTTP 状态 401，以及 JSON 里的 code 也是 401

    @Test
    void 普通用户访问用户列表返回403() throws Exception {
        String token = jwtUtil.createToken(7, "normal",1);

        mockMvc.perform(get("/api/users")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403));
    }
    @Test
    void 访问不存在的资料返回404() throws Exception {
        when(documentMapper.findById(999999)).thenReturn(null);
        String token = jwtUtil.createToken(7, "normal",1);
        mockMvc.perform(get("/api/documents/999999")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(404));
    }
    }
