package ru.content.management.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import ru.content.management.model.ContentType;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class PopularityService {

    public static final int TOP_LIMIT = 10;

    private static final String RANKING_KEY_PREFIX = "content:ranking:";
    private static final Duration KEY_TTL = Duration.ofHours(2);
    private static final DateTimeFormatter HOUR_FORMAT = DateTimeFormatter.ofPattern("yyyyMMddHH", Locale.ROOT);

    private final StringRedisTemplate redisTemplate;

    public void recordView(ContentType contentType, Long contentId) {
        if (contentId == null) {
            return;
        }

        try {
            String key = rankingKey(contentType);
            redisTemplate.opsForZSet().incrementScore(key, contentId.toString(), 1D);
            redisTemplate.expire(key, KEY_TTL);
        } catch (RuntimeException ex) {
            log.warn("Не удалось учесть просмотр {}:{}: {}", contentType, contentId, ex.getMessage());
        }
    }

    public void remove(ContentType contentType, Long contentId) {
        if (contentId == null) {
            return;
        }

        try {
            redisTemplate.opsForZSet().remove(rankingKey(contentType), contentId.toString());
        } catch (RuntimeException ex) {
            log.warn("Не удалось удалить {}:{} из рейтинга: {}", contentType, contentId, ex.getMessage());
        }
    }

    public List<Long> findTopIds(ContentType contentType) {
        Set<String> members;
        try {
            members = redisTemplate.opsForZSet()
                    .reverseRange(rankingKey(contentType), 0, TOP_LIMIT - 1L);
        } catch (RuntimeException ex) {
            log.warn("Не удалось прочитать рейтинг {} из Redis: {}", contentType, ex.getMessage());
            return List.of();
        }

        if (members == null || members.isEmpty()) {
            return List.of();
        }

        List<Long> ids = new ArrayList<>(members.size());
        for (String member : members) {
            ids.add(Long.parseLong(member));
        }
        return ids;
    }

    private String rankingKey(ContentType contentType) {
        String hour = LocalDateTime.now(ZoneOffset.UTC).format(HOUR_FORMAT);
        return RANKING_KEY_PREFIX + contentType.name() + ":hour:" + hour;
    }
}
