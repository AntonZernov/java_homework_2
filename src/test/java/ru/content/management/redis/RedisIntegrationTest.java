package ru.content.management.redis;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.test.web.servlet.MockMvc;
import ru.content.management.dto.ArticleCreateDTO;
import ru.content.management.dto.ArticleDTO;
import ru.content.management.dto.ArticleUpdateDTO;
import ru.content.management.dto.PopularContentDTO;
import ru.content.management.repository.ArticleRepository;
import ru.content.management.service.ArticleService;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Требует доступный Redis. Без Redis тест пропускается.
 */
@SpringBootTest
@AutoConfigureMockMvc
class RedisIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ArticleService articleService;

    @Autowired
    private ArticleRepository articleRepository;

    @Autowired
    private StringRedisTemplate redisTemplate;

    @BeforeAll
    static void requireRedis() {
        String host = System.getenv().getOrDefault("REDIS_HOST", "localhost");
        int port = Integer.parseInt(System.getenv().getOrDefault("REDIS_PORT", "6379"));
        Assumptions.assumeTrue(isReachable(host, port),
                "Redis недоступен на " + host + ":" + port + " — интеграционный тест пропущен");
    }

    @BeforeEach
    void setUp() {
        articleRepository.deleteAll();
        Set<String> keys = redisTemplate.keys("content:*");
        if (keys != null && !keys.isEmpty()) {
            redisTemplate.delete(keys);
        }
    }

    @Test
    void viewsAreCollectedAutomaticallyAndRankedTest() throws Exception {
        ArticleDTO first = articleService.create(article("First"));
        articleService.create(article("Second"));

        // Первый запрос — из БД, второй — уже из кеша Redis: просмотр должен быть учтен в обоих случаях.
        mockMvc.perform(get("/articles/{id}", first.getId())).andExpect(status().isOk());
        mockMvc.perform(get("/articles/{id}", first.getId())).andExpect(status().isOk());

        List<PopularContentDTO> top = articleService.findPopular();

        assertEquals(1, top.size());
        assertEquals(first.getId(), top.getFirst().getContentId());
        assertEquals("First", top.getFirst().getTitle());
        assertEquals(1, top.getFirst().getRank());

        Set<String> keys = redisTemplate.keys("content:ranking:ARTICLE:hour:*");
        assertNotNull(keys);
        assertFalse(keys.isEmpty());
    }

    @Test
    void popularIsEmptyWithoutViewsTest() {
        articleService.create(article("Nobody reads me"));

        assertTrue(articleService.findPopular().isEmpty());
    }

    @Test
    void cacheIsEvictedAfterUpdateTest() {
        ArticleDTO created = articleService.create(article("Cached"));

        assertEquals("Cached", articleService.findById(created.getId()).getTitle());
        assertFalse(Objects.requireNonNullElse(
                redisTemplate.keys("content:cache:articles::*"), Set.of()).isEmpty());

        ArticleUpdateDTO update = new ArticleUpdateDTO();
        update.setTitle("Updated");
        articleService.update(created.getId(), update);

        assertTrue(Objects.requireNonNullElse(
                redisTemplate.keys("content:cache:articles::*"), Set.of()).isEmpty());

        assertEquals("Updated", articleService.findById(created.getId()).getTitle());
    }

    @Test
    void deleteRemovesRankingEntryTest() throws Exception {
        ArticleDTO created = articleService.create(article("To delete"));

        mockMvc.perform(get("/articles/{id}", created.getId())).andExpect(status().isOk());
        assertFalse(articleService.findPopular().isEmpty());

        String rankingKey = "content:ranking:ARTICLE:hour:"
                + LocalDateTime.now(ZoneOffset.UTC).format(DateTimeFormatter.ofPattern("yyyyMMddHH"));
        assertNotNull(redisTemplate.opsForZSet().score(rankingKey, created.getId().toString()));

        mockMvc.perform(delete("/articles/{id}", created.getId()))
                .andExpect(status().isNoContent());

        assertNull(redisTemplate.opsForZSet().score(rankingKey, created.getId().toString()));
        assertTrue(articleService.findPopular().isEmpty());
        assertTrue(Objects.requireNonNullElse(
                redisTemplate.keys("content:cache:articles::*"), Set.of()).isEmpty());
    }

    private static boolean isReachable(String host, int port) {
        try (java.net.Socket socket = new java.net.Socket()) {
            socket.connect(new java.net.InetSocketAddress(host, port), 500);
            return true;
        } catch (Exception ex) {
            return false;
        }
    }

    private ArticleCreateDTO article(String title) {
        ArticleCreateDTO dto = new ArticleCreateDTO();
        dto.setTitle(title);
        dto.setText("Text of " + title);
        dto.setAuthor("Author");
        return dto;
    }
}
