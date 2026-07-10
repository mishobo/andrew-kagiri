package com.school.web;

import com.school.TestDataSupport;
import com.school.domain.core.Role;
import com.school.domain.core.School;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthFlowTest extends TestDataSupport {

    @Autowired
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        wipeTenantData();
        School school = school("100", "Test Academy");
        user(school, Role.SCHOOL_ADMIN, "Test Admin", "admin@test.ac.ke", "secret123");
    }

    @Test
    void loginPageIsPublic() throws Exception {
        mockMvc.perform(get("/login")).andExpect(status().isOk());
    }

    @Test
    void protectedPageRedirectsToLogin() throws Exception {
        mockMvc.perform(get("/dashboard"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
    }

    @Test
    void validCredentialsAuthenticate() throws Exception {
        mockMvc.perform(formLogin().user("admin@test.ac.ke").password("secret123"))
                .andExpect(authenticated().withUsername("admin@test.ac.ke"))
                .andExpect(redirectedUrlPattern("/dashboard*"));
    }

    @Test
    void invalidCredentialsAreRejected() throws Exception {
        mockMvc.perform(formLogin().user("admin@test.ac.ke").password("wrong"))
                .andExpect(unauthenticated());
    }
}
