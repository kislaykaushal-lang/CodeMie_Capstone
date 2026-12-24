package com.epam.erms;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

/** EPMCDMETST-83596: context starts and protected endpoints require authentication. */
@SpringBootTest
@AutoConfigureMockMvc
class SecuritySmokeTest {
    @Autowired
    private MockMvc mvc;

    @Test
    void missingCredentialsAreUnauthenticated() throws Exception {
        mvc.perform(get("/api/claims/1")).andExpect(status().isUnauthorized());
    }

    @Test
    void tamperedTokenIsUnauthenticated() throws Exception {
        mvc.perform(get("/api/claims/1").header("Authorization", "Bearer not.a.token"))
                .andExpect(status().isUnauthorized());
    }
}
