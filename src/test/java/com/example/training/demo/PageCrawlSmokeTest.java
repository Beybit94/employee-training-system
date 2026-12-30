package com.example.training.demo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import com.example.training.user.AppUserPrincipal;
import com.example.training.user.UserRepository;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/**
 * Smoke-тест без транзакции теста (как в реальном запросе): под каждой ролью обходит все внутренние ссылки,
 * начиная с главной, на демо-данных, и проверяет, что ни одна страница не падает.
 * Ловит ошибки, которые маскируются транзакционными тестами (например, ленивую загрузку в шаблонах).
 */
@SpringBootTest(properties = {
        "app.demo-data.enabled=true",
        "spring.datasource.url=jdbc:h2:mem:crawl-test;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH;DB_CLOSE_DELAY=-1"
})
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DirtiesContext
class PageCrawlSmokeTest {

    private static final Pattern HREF = Pattern.compile("href=\"(/[^\"#]*)\"");

    @Autowired MockMvc mvc;
    @Autowired UserRepository users;

    @ParameterizedTest
    @ValueSource(strings = {"admin@company.local", "manager@company.local", "ivanov@company.local",
            "petrova@company.local", "sidorov@company.local", "kuznetsova@company.local", "popov@company.local"})
    void everyReachablePageRenders(String email) throws Exception {
        var principal = new AppUserPrincipal(users.findByEmail(email).orElseThrow());
        Deque<String> queue = new ArrayDeque<>(List.of("/"));
        Set<String> seen = new HashSet<>(queue);
        List<String> failures = new ArrayList<>();
        int visited = 0;
        while (!queue.isEmpty() && visited < 400) {
            String url = queue.poll();
            visited++;
            MvcResult result = mvc.perform(get(url).with(user(principal))).andReturn();
            int status = result.getResponse().getStatus();
            if (status >= 400) {
                failures.add(url + " -> " + status);
                continue;
            }
            if (status != 200) {
                continue; // редиректы (например, тест недоступен) — допустимы
            }
            Matcher m = HREF.matcher(result.getResponse().getContentAsString());
            while (m.find()) {
                String link = m.group(1).replace("&amp;", "&");
                if (link.startsWith("/css") || link.endsWith(".csv") || link.equals("/logout")) {
                    continue;
                }
                if (seen.add(link)) {
                    queue.add(link);
                }
            }
        }
        assertThat(failures).as("pages failed for " + email).isEmpty();
        assertThat(visited).isGreaterThan(3);
    }
}
