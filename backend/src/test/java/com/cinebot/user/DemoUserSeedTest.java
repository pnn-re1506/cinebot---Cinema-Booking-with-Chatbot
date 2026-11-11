package com.cinebot.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.cinebot.IntegrationTestBase;
import com.cinebot.common.domain.Role;
import com.cinebot.user.domain.UserAccount;
import com.cinebot.user.domain.VipMembership;
import com.cinebot.user.infra.DemoUserSeedRunner;
import com.cinebot.user.infra.DemoUserSeeder;
import com.cinebot.user.infra.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.ApplicationContext;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(OutputCaptureExtension.class)
class DemoUserSeedTest extends IntegrationTestBase {

    @Autowired
    private ApplicationContext context;

    @Autowired
    private DemoUserSeeder seeder;

    @Autowired
    private UserRepository users;

    @Autowired
    private Clock clock;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void seedIsIdempotentAndKeepsTheVipAccountActive(CapturedOutput output) throws Exception {
        assertThat(context.getBeansOfType(DemoUserSeedRunner.class)).isEmpty();
        seeder.seed();
        long memberId = id("member@cinebot.demo");
        long vipId = id("vip@cinebot.demo");
        long adminId = id("admin@cinebot.demo");

        seeder.seed();

        UserAccount member = users.findByEmail("member@cinebot.demo").orElseThrow();
        UserAccount vip = users.findByEmail("vip@cinebot.demo").orElseThrow();
        UserAccount admin = users.findByEmail("admin@cinebot.demo").orElseThrow();
        Instant now = Instant.now(clock);
        assertThat(member.getId()).isEqualTo(memberId);
        assertThat(vip.getId()).isEqualTo(vipId);
        assertThat(admin.getId()).isEqualTo(adminId);
        assertThat(member.isSeed()).isTrue();
        assertThat(vip.isSeed()).isTrue();
        assertThat(admin.isSeed()).isTrue();
        assertThat(member.getRole()).isEqualTo(Role.CUSTOMER);
        assertThat(admin.getRole()).isEqualTo(Role.ADMIN);
        assertThat(vip.getRole()).isEqualTo(Role.CUSTOMER);
        assertThat(VipMembership.isVip(member.getVipSince(), member.getVipUntil(), now)).isFalse();
        assertThat(member.getVipSince()).isNull();
        assertThat(VipMembership.isVip(vip.getVipSince(), vip.getVipUntil(), now)).isTrue();
        assertThat(vip.getVipUntil()).isAfter(vip.getVipSince());
        assertThat(admin.getVipSince()).isNull();
        assertThat(member.getPasswordHash()).startsWith("$2");
        assertThat(jdbc.queryForObject("select count(*) from users where email = ?", Integer.class, "vip@cinebot.demo"))
                .isEqualTo(1);

        String password = objectMapper.readTree(new ClassPathResource("seed/users.json").getInputStream())
                .get("password")
                .asText();
        assertThat(member.getPasswordHash()).doesNotContain(password);

        mockMvc.perform(post("/api/auth/login")
                        .header("X-Requested-With", "XMLHttpRequest")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"admin@cinebot.demo\",\"password\":\"" + password + "\"}")
                        .with(request -> {
                            request.setRemoteAddr("10.9.9." + Math.floorMod(UUID.randomUUID().hashCode(), 200));
                            return request;
                        }))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.role").value("ADMIN"))
                .andExpect(jsonPath("$.user.isVip").value(false));
        assertThat(output.getAll()).doesNotContain(password);
    }

    private long id(String email) {
        return users.findByEmail(email).orElseThrow().getId();
    }
}
