package com.seulgae.techblog.auth;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.seulgae.techblog.global.config.ClockConfig;
import com.seulgae.techblog.global.security.PasswordConfig;
import com.seulgae.techblog.global.security.SecurityConfig;
import com.seulgae.techblog.user.User;
import com.seulgae.techblog.user.UserRepository;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(AuthController.class)
@Import({SecurityConfig.class, PasswordConfig.class, ClockConfig.class, LoginAttemptLimiter.class})
class AuthControllerTest {

    @Autowired MockMvc mvc;
    @MockitoBean UserRepository userRepository;

    @BeforeEach
    void setUp() {
        String hash = new BCryptPasswordEncoder().encode("correct-password");
        when(userRepository.findByUsername(anyString())).thenReturn(Optional.empty());
        when(userRepository.findByUsername("seulgae")).thenReturn(Optional.of(new User("seulgae", hash, "ADMIN")));
    }

    private static String body(String username, String password) {
        return "{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}";
    }

    @Test
    void 로그인_후_me는_계정을_돌려주고_로그아웃하면_401() throws Exception {
        MockHttpSession session = new MockHttpSession();
        mvc.perform(post("/api/auth/login").session(session).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(body("seulgae", "correct-password")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("seulgae"));

        mvc.perform(get("/api/auth/me").session(session)).andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("seulgae"));

        mvc.perform(post("/api/auth/logout").session(session).with(csrf())).andExpect(status().isNoContent());
        mvc.perform(get("/api/auth/me").session(session)).andExpect(status().isUnauthorized());
    }

    @Test
    void 비밀번호가_틀리면_401() throws Exception {
        mvc.perform(post("/api/auth/login").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(body("seulgae", "wrong")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void 다섯_번_실패하면_맞는_비밀번호도_429() throws Exception {
        for (int i = 0; i < 5; i++) {
            mvc.perform(post("/api/auth/login").with(csrf())
                    .contentType(MediaType.APPLICATION_JSON).content(body("locked", "wrong")));
        }
        when(userRepository.findByUsername("locked")).thenReturn(Optional.of(
                new User("locked", new BCryptPasswordEncoder().encode("correct-password"), "ADMIN")));
        mvc.perform(post("/api/auth/login").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(body("locked", "correct-password")))
                .andExpect(status().isTooManyRequests());
    }

    @Test
    void CSRF_토큰을_발급한다() throws Exception {
        mvc.perform(get("/api/auth/csrf")).andExpect(status().isOk()).andExpect(jsonPath("$.token").isNotEmpty());
    }
}
