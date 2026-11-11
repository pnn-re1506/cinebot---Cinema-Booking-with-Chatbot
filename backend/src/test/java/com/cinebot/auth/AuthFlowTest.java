package com.cinebot.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.cinebot.IntegrationTestBase;
import com.cinebot.auth.domain.RefreshToken;
import com.cinebot.auth.domain.RefreshTokenSecrets;
import com.cinebot.auth.infra.RefreshTokenRepository;
import com.cinebot.user.application.UserQueryService;
import com.cinebot.user.infra.DemoUserSeeder;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.Cookie;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@ExtendWith(OutputCaptureExtension.class)
class AuthFlowTest extends IntegrationTestBase {

    private static final String REQUESTED_WITH = "XMLHttpRequest";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JwtDecoder jwtDecoder;

    @Autowired
    private Clock clock;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private RefreshTokenRepository refreshTokens;

    @Autowired
    private UserQueryService userQueryService;

    @Autowired
    private DemoUserSeeder seeder;

    @Test
    void registerLogsInAndSetsTheRefreshCookie() throws Exception {
        String email = email();
        MvcResult result = register(email, "Passw0rd", "0901234567", null, ip());
        assertThat(result.getResponse().getStatus()).isEqualTo(201);
        String setCookie = setCookie(result);
        assertThat(setCookie).contains("Path=/api/auth", "Max-Age=604800", "HttpOnly", "Secure", "SameSite=Strict");
        assertThat(setCookie).startsWith("cb_refresh=");
        String refresh = cookieValue(setCookie);
        assertThat(result.getResponse().getContentAsString()).doesNotContain(refresh).doesNotContain("Passw0rd");

        Jwt jwt = jwtDecoder.decode(accessToken(result));
        long userId = json(result).path("user").path("id").asLong();
        assertThat(jwt.getSubject()).isEqualTo(Long.toString(userId));
        assertThat(jwt.getClaimAsString("role")).isEqualTo("CUSTOMER");
        assertThat(jwt.getId()).isNotBlank();
        assertThat(Duration.between(jwt.getIssuedAt(), jwt.getExpiresAt())).isEqualTo(Duration.ofMinutes(15));
        assertThat(json(result).path("tokenType").asText()).isEqualTo("Bearer");
        assertThat(json(result).path("expiresIn").asLong()).isEqualTo(900);
        assertThat(json(result).path("user").path("email").asText()).isEqualTo(email);
        assertThat(json(result).path("user").path("isVip").asBoolean()).isFalse();
        assertThat(json(result).path("user").path("preferredLocale").asText()).isEqualTo("vi");

        String hash = jdbc.queryForObject("select password_hash from users where id = ?", String.class, userId);
        assertThat(hash).startsWith("$2").doesNotContain("Passw0rd");
        assertThat(userQueryService.findContact(userId)).hasValueSatisfying(contact -> {
            assertThat(contact.email()).isEqualTo(email);
            assertThat(contact.phone()).isEqualTo("0901234567");
            assertThat(contact.preferredLocale().getLanguage()).isEqualTo("vi");
        });
        assertThat(userQueryService.findContact(Long.MAX_VALUE)).isEmpty();

        mockMvc.perform(get("/api/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + jwt.getTokenValue()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.isVip").value(false))
                .andExpect(jsonPath("$.vipUntil").value(nullValue()));
    }

    @Test
    void registerRejectsInvalidFields() throws Exception {
        String address = ip();
        expectProblem(register(email(), "abcdefgh", "0901234567", "vi", address), 400, "VALIDATION_FAILED");
        expectProblem(register(email(), "12345678", "0901234567", "vi", address), 400, "VALIDATION_FAILED");
        expectProblem(register(email(), "short1", "0901234567", "vi", address), 400, "VALIDATION_FAILED");
        MvcResult phone = register(email(), "Passw0rd", "0123456789", "vi", address);
        expectProblem(phone, 400, "VALIDATION_FAILED");
        assertThat(phone.getResponse().getContentAsString()).contains("phone");
        expectProblem(register(email(), "Passw0rd", "0901234567", "fr", address), 400, "VALIDATION_FAILED");
        expectProblem(register("not-an-email", "Passw0rd", "0901234567", "vi", address), 400, "VALIDATION_FAILED");
    }

    @Test
    void duplicateEmailIsRejectedRegardlessOfCase() throws Exception {
        String email = email();
        MvcResult created = register(email.toUpperCase(), "Passw0rd", "0901234567", "en", ip());
        assertThat(created.getResponse().getStatus()).isEqualTo(201);
        assertThat(json(created).path("user").path("email").asText()).isEqualTo(email);
        MvcResult again = register(email, "Passw0rd", "0987654321", "vi", ip());
        expectProblem(again, 409, "EMAIL_TAKEN");
    }

    @Test
    void loginAcceptsNormalisedEmailAndRejectsUnknownAndWrongPasswordsTheSameWay() throws Exception {
        String email = email();
        register(email, "Passw0rd", "0901234567", "vi", ip());
        MvcResult ok = login(email.toUpperCase(), "Passw0rd", ip());
        assertThat(ok.getResponse().getStatus()).isEqualTo(200);
        assertThat(cookieValue(setCookie(ok))).isNotBlank();

        MvcResult unknown = login("missing-" + UUID.randomUUID() + "@example.com", "Passw0rd", ip());
        MvcResult wrong = login(email, "Passw0rd2", ip());
        expectProblem(unknown, 401, "INVALID_CREDENTIALS");
        expectProblem(wrong, 401, "INVALID_CREDENTIALS");
        assertThat(unknown.getResponse().getContentAsString()).isEqualTo(wrong.getResponse().getContentAsString());
        assertThat(unknown.getResponse().getContentAsString()).doesNotContain(email).doesNotContain("Passw0rd");
    }

    @Test
    void refreshRotatesAndAReplayInsideGraceReturnsTheSuccessor() throws Exception {
        Registered registered = registerUser();
        MvcResult first = refresh(registered.refresh(), ip());
        assertThat(first.getResponse().getStatus()).isEqualTo(200);
        String successor = cookieValue(setCookie(first));
        assertThat(successor).isNotEqualTo(registered.refresh());
        assertThat(accessToken(first)).isNotBlank();

        MvcResult replay = refresh(registered.refresh(), ip());
        assertThat(replay.getResponse().getStatus()).isEqualTo(200);
        assertThat(cookieValue(setCookie(replay))).isEqualTo(successor);
        assertThat(accessToken(replay)).isNotEqualTo(accessToken(first));

        MvcResult rotated = refresh(successor, ip());
        assertThat(rotated.getResponse().getStatus()).isEqualTo(200);
        assertThat(cookieValue(setCookie(rotated))).isNotEqualTo(successor);
        assertThat(refreshTokens.findByUserId(registered.userId())).hasSize(3);
        assertThat(refreshTokens.findByUserId(registered.userId()))
                .allMatch(token -> token.getRevokedAt() == null);
    }

    @Test
    void reuseAfterGraceRevokesTheFamily() throws Exception {
        Registered registered = registerUser();
        MvcResult rotated = refresh(registered.refresh(), ip());
        String successor = cookieValue(setCookie(rotated));
        jdbc.update(
                "update refresh_tokens set created_at = ? where token_hash = ?",
                Timestamp.from(Instant.now(clock).minusSeconds(11)),
                RefreshTokenSecrets.hash(successor));

        MvcResult reused = refresh(registered.refresh(), ip());
        expectProblem(reused, 401, "TOKEN_REUSED");

        MvcResult successorAttempt = refresh(successor, ip());
        expectProblem(successorAttempt, 401, "UNAUTHENTICATED");
        List<RefreshToken> family = refreshTokens.findByUserId(registered.userId());
        assertThat(family).hasSize(2).allMatch(token -> token.getRevokedAt() != null);
    }

    @Test
    void expiredRefreshIsUnauthenticatedAndDoesNotRevokeTheFamily() throws Exception {
        Registered registered = registerUser();
        jdbc.update(
                "update refresh_tokens set expires_at = ? where token_hash = ?",
                Timestamp.from(Instant.now(clock).minusSeconds(5)),
                RefreshTokenSecrets.hash(registered.refresh()));
        expectProblem(refresh(registered.refresh(), ip()), 401, "UNAUTHENTICATED");
        assertThat(refreshTokens.findByUserId(registered.userId())).allMatch(token -> token.getRevokedAt() == null);
    }

    @Test
    void logoutClearsTheCookieAndRevokesTheFamily() throws Exception {
        Registered registered = registerUser();
        MvcResult loggedOut = mockMvc.perform(post("/api/auth/logout")
                        .header("X-Requested-With", REQUESTED_WITH)
                        .cookie(new Cookie("cb_refresh", registered.refresh())))
                .andExpect(status().isNoContent())
                .andReturn();
        String cleared = setCookie(loggedOut);
        assertThat(cleared).contains("Max-Age=0", "Path=/api/auth", "HttpOnly");
        assertThat(cookieValue(cleared)).isEmpty();
        expectProblem(refresh(registered.refresh(), ip()), 401, "UNAUTHENTICATED");
        assertThat(refreshTokens.findByUserId(registered.userId())).allMatch(token -> token.getRevokedAt() != null);

        mockMvc.perform(post("/api/auth/logout").header("X-Requested-With", REQUESTED_WITH))
                .andExpect(status().isNoContent());
    }

    @Test
    void missingRequestedWithHeaderIsForbidden() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"a@example.com\",\"password\":\"Passw0rd\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
        expectProblem(refresh(null, ip()), 401, "UNAUTHENTICATED");
    }

    @Test
    void loginAndRegisterAreRateLimited() throws Exception {
        String loginIp = ip();
        String email = email();
        register(email, "Passw0rd", "0901234567", "vi", ip());
        for (int i = 0; i < 10; i++) {
            expectProblem(login(email, "WrongPass1", loginIp), 401, "INVALID_CREDENTIALS");
        }
        MvcResult limited = login(email, "WrongPass1", loginIp);
        expectProblem(limited, 429, "RATE_LIMITED");
        assertThat(limited.getResponse().getHeader(HttpHeaders.RETRY_AFTER)).matches("[1-9]\\d*");

        String registerIp = ip();
        String taken = email();
        assertThat(register(taken, "Passw0rd", "0901234567", "vi", registerIp).getResponse().getStatus()).isEqualTo(201);
        for (int i = 0; i < 4; i++) {
            expectProblem(register(taken, "Passw0rd", "0901234567", "vi", registerIp), 409, "EMAIL_TAKEN");
        }
        MvcResult blocked = register(email(), "Passw0rd", "0901234567", "vi", registerIp);
        expectProblem(blocked, 429, "RATE_LIMITED");
        assertThat(blocked.getResponse().getHeader(HttpHeaders.RETRY_AFTER)).isNotBlank();
    }

    @Test
    void rolesFollowSecurityConfigAndProfileUpdatesStayOnTheOwner() throws Exception {
        mockMvc.perform(get("/api/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));

        Registered customer = registerUser();
        mockMvc.perform(get("/api/admin/probe").header(HttpHeaders.AUTHORIZATION, "Bearer " + customer.accessToken()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));

        mockMvc.perform(put("/api/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customer.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "fullName", "Updated Name",
                                "phone", "+84912345678",
                                "preferredLocale", "en"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Updated Name"))
                .andExpect(jsonPath("$.phone").value("+84912345678"))
                .andExpect(jsonPath("$.preferredLocale").value("en"))
                .andExpect(jsonPath("$.email").value(customer.email()));
        assertThat(userQueryService.findContact(customer.userId())).hasValueSatisfying(contact -> {
            assertThat(contact.fullName()).isEqualTo("Updated Name");
            assertThat(contact.phone()).isEqualTo("+84912345678");
            assertThat(contact.preferredLocale().getLanguage()).isEqualTo("en");
        });

        mockMvc.perform(put("/api/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customer.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Updated Name\",\"phone\":\"123\",\"preferredLocale\":\"en\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));

        Instant now = Instant.now(clock);
        jdbc.update(
                "update users set vip_since = ?, vip_until = ? where id = ?",
                Timestamp.from(now.minusSeconds(60)),
                Timestamp.from(now.plusSeconds(3600)),
                customer.userId());
        mockMvc.perform(get("/api/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + customer.accessToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isVip").value(true));
        jdbc.update("update users set vip_since = null where id = ?", customer.userId());
        mockMvc.perform(get("/api/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + customer.accessToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isVip").value(false))
                .andExpect(jsonPath("$.vipUntil").isNotEmpty());

        seeder.seed();
        MvcResult admin = login("admin@cinebot.demo", "Demo1234", ip());
        assertThat(admin.getResponse().getStatus()).isEqualTo(200);
        mockMvc.perform(get("/api/admin/probe").header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken(admin)))
                .andExpect(status().isNotFound());
    }

    @Test
    void loginDoesNotLogPasswordsOrTokens(CapturedOutput output) throws Exception {
        String email = email();
        String password = "SessionLog9";
        register(email, password, "0901234567", "vi", ip());
        MvcResult success = login(email, password, ip());
        assertThat(success.getResponse().getStatus()).isEqualTo(200);
        String access = accessToken(success);
        String refresh = cookieValue(setCookie(success));
        MvcResult failure = login(email, "SessionMiss9", ip());
        expectProblem(failure, 401, "INVALID_CREDENTIALS");

        String logs = output.getAll();
        assertThat(logs).doesNotContain(password).doesNotContain("SessionMiss9").doesNotContain(access).doesNotContain(refresh);
        assertThat(logs).doesNotContain(email);
    }

    @Test
    void concurrentRefreshReturnsOneSuccessor() throws Exception {
        Registered registered = registerUser();
        ExecutorService pool = Executors.newFixedThreadPool(2);
        java.util.concurrent.CountDownLatch start = new java.util.concurrent.CountDownLatch(1);
        Callable<String> call = () -> {
            start.await(5, TimeUnit.SECONDS);
            MvcResult result = refresh(registered.refresh(), ip());
            assertThat(result.getResponse().getStatus()).isEqualTo(200);
            return cookieValue(setCookie(result));
        };
        try {
            Future<String> first = pool.submit(call);
            Future<String> second = pool.submit(call);
            start.countDown();
            assertThat(first.get(15, TimeUnit.SECONDS)).isEqualTo(second.get(15, TimeUnit.SECONDS));
        } finally {
            pool.shutdownNow();
        }
        assertThat(jdbc.queryForObject(
                        "select count(*) from refresh_tokens where user_id = ?", Integer.class, registered.userId()))
                .isEqualTo(2);
    }

    private Registered registerUser() throws Exception {
        String email = email();
        MvcResult result = register(email, "Passw0rd", "0901234567", "vi", ip());
        assertThat(result.getResponse().getStatus()).isEqualTo(201);
        return new Registered(
                email,
                json(result).path("user").path("id").asLong(),
                accessToken(result),
                cookieValue(setCookie(result)));
    }

    private MvcResult register(String email, String password, String phone, String locale, String remoteAddr)
            throws Exception {
        Map<String, Object> body = new java.util.LinkedHashMap<>();
        body.put("email", email);
        body.put("password", password);
        body.put("fullName", "Test User");
        body.put("phone", phone);
        if (locale != null) {
            body.put("preferredLocale", locale);
        }
        return perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(json(body)), remoteAddr);
    }

    private MvcResult login(String email, String password, String remoteAddr) throws Exception {
        return perform(
                post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", email, "password", password))),
                remoteAddr);
    }

    private MvcResult refresh(String rawToken, String remoteAddr) throws Exception {
        MockHttpServletRequestBuilder request = post("/api/auth/refresh");
        if (rawToken != null) {
            request.cookie(new Cookie("cb_refresh", rawToken));
        }
        return perform(request, remoteAddr);
    }

    private MvcResult perform(MockHttpServletRequestBuilder request, String remoteAddr) throws Exception {
        return mockMvc.perform(request.header("X-Requested-With", REQUESTED_WITH).with(servlet -> {
                    servlet.setRemoteAddr(remoteAddr);
                    return servlet;
                }))
                .andReturn();
    }

    private static void expectProblem(MvcResult result, int status, String code) throws Exception {
        assertThat(result.getResponse().getStatus()).isEqualTo(status);
        assertThat(result.getResponse().getContentType()).contains(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        assertThat(com.jayway.jsonpath.JsonPath.read(result.getResponse().getContentAsString(), "$.code").toString())
                .isEqualTo(code);
    }

    private com.fasterxml.jackson.databind.JsonNode json(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }

    private String json(Object body) throws Exception {
        return objectMapper.writeValueAsString(body);
    }

    private static String accessToken(MvcResult result) throws Exception {
        return com.jayway.jsonpath.JsonPath.read(result.getResponse().getContentAsString(), "$.accessToken");
    }

    private static String setCookie(MvcResult result) {
        return result.getResponse().getHeaders(HttpHeaders.SET_COOKIE).stream()
                .filter(header -> header.startsWith("cb_refresh="))
                .findFirst()
                .orElseThrow();
    }

    private static String cookieValue(String header) {
        int start = "cb_refresh=".length();
        int end = header.indexOf(';');
        return end < 0 ? header.substring(start) : header.substring(start, end);
    }

    private static String email() {
        return "user-" + UUID.randomUUID() + "@example.com";
    }

    private static String ip() {
        int n = UUID.randomUUID().hashCode() & 0x7fffffff;
        return "10." + (n % 200 + 1) + "." + ((n / 200) % 200 + 1) + "." + ((n / 40000) % 200 + 1);
    }

    private record Registered(String email, long userId, String accessToken, String refresh) {
    }
}
