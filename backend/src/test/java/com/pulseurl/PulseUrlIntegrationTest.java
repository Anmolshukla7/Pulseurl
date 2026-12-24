package com.pulseurl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.pulseurl.entity.ShortUrl;
import com.pulseurl.repository.ShortUrlRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PulseUrlIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ShortUrlRepository shortUrlRepository;

    @Test
    void authShortenRedirectAnalyticsAndToggleFlow() throws Exception {
        // 1. Register user
        String registerBody = """
                {
                  "name": "Anmol Kumar",
                  "email": "anmol@pulseurl.dev",
                  "password": "Password123"
                }
                """;
        MvcResult authRes = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn();

        String token = objectMapper.readTree(authRes.getResponse().getContentAsString()).get("token").asText();

        // 2. Create Base62 short URL
        String createBody = """
                {
                  "originalUrl": "https://spring.io/projects/spring-boot",
                  "title": "Spring Boot Docs",
                  "ttlHours": 48
                }
                """;
        MvcResult createRes = mockMvc.perform(post("/api/urls")
                        .header("Authorization", "Bearer " + token)
                        .header("X-Forwarded-For", "10.0.0.1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody))
                .andExpect(status().isCreated())
                .andExpect(header().exists("X-Rate-Limit-Remaining"))
                .andExpect(jsonPath("$.shortCode").isNotEmpty())
                .andExpect(jsonPath("$.customAlias").value(false))
                .andReturn();

        JsonNode createdJson = objectMapper.readTree(createRes.getResponse().getContentAsString());
        String shortCode = createdJson.get("shortCode").asText();

        // 3. Create custom alias & verify duplicate returns 409 Conflict
        String aliasBody = """
                {
                  "originalUrl": "https://github.com/Anmolshukla7",
                  "customAlias": "my-github"
                }
                """;
        mockMvc.perform(post("/api/urls")
                        .header("Authorization", "Bearer " + token)
                        .header("X-Forwarded-For", "10.0.0.2")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(aliasBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.shortCode").value("my-github"));

        mockMvc.perform(post("/api/urls")
                        .header("Authorization", "Bearer " + token)
                        .header("X-Forwarded-For", "10.0.0.2")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(aliasBody))
                .andExpect(status().isConflict());

        // 4. Redirect & trigger async analytics
        mockMvc.perform(get("/" + shortCode)
                        .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) Chrome/131.0.0.0 Safari/537.36")
                        .header("Referer", "https://github.com/Anmolshukla7")
                        .header("X-Forwarded-For", "10.0.0.3"))
                .andExpect(status().isFound())
                .andExpect(header().string("Location", "https://spring.io/projects/spring-boot"));

        // Allow @Async click writer a brief moment to commit
        Thread.sleep(350);

        // 5. Verify analytics breakdown
        MvcResult analyticsRes = mockMvc.perform(get("/api/urls/" + shortCode + "/analytics")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalClicks").value(1))
                .andExpect(jsonPath("$.browsers[0].name").value("Chrome"))
                .andExpect(jsonPath("$.operatingSystems[0].name").value("Windows"))
                .andExpect(jsonPath("$.referrers[0].name").value("github.com"))
                .andReturn();

        assertThat(analyticsRes.getResponse().getContentAsString()).contains("Spring Boot Docs");

        // 6. Toggle disable -> redirect returns 404
        mockMvc.perform(patch("/api/urls/" + shortCode + "/toggle")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));

        mockMvc.perform(get("/" + shortCode))
                .andExpect(status().isNotFound());
    }

    @Test
    void expiredShortUrlReturns410Gone() throws Exception {
        ShortUrl expired = ShortUrl.builder()
                .shortCode("exp999")
                .originalUrl("https://example.com")
                .expiresAt(Instant.now().minus(1, ChronoUnit.HOURS))
                .active(true)
                .build();
        shortUrlRepository.save(expired);

        mockMvc.perform(get("/exp999")
                        .header("X-Forwarded-For", "10.0.0.99"))
                .andExpect(status().isGone());
    }

    @Test
    void rateLimiterBlocksExcessCreateRequestsWith429() throws Exception {
        String body = """
                {
                  "originalUrl": "https://example.org/docs"
                }
                """;
        for (int i = 0; i < 15; i++) {
            mockMvc.perform(post("/api/urls")
                            .header("X-Forwarded-For", "192.168.99.77")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isCreated());
        }

        mockMvc.perform(post("/api/urls")
                        .header("X-Forwarded-For", "192.168.99.77")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists("Retry-After"));
    }
}
