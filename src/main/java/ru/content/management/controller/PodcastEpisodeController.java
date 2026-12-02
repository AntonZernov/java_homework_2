package ru.content.management.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ru.content.management.dto.PodcastEpisodeDTO;
import ru.content.management.dto.PodcastEpisodeUpdateDTO;
import ru.content.management.dto.PopularContentDTO;
import ru.content.management.model.ContentType;
import ru.content.management.service.PodcastService;
import ru.content.management.service.PopularityService;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/episodes")
@Tag(name = "PodcastEpisode", description = "API для управления эпизодами подкастов")
public class PodcastEpisodeController {

    private final PodcastService podcastService;
    private final PopularityService popularityService;

    @GetMapping("/{episodeId}")
    @Operation(summary = "Получить эпизод по ID")
    @ResponseStatus(HttpStatus.OK)
    public PodcastEpisodeDTO findById(@PathVariable Long episodeId) {
        PodcastEpisodeDTO episode = podcastService.findEpisodeById(episodeId);
        popularityService.recordView(ContentType.EPISODE, episode.getId());
        return episode;
    }

    @GetMapping("/popular")
    @Operation(summary = "Топ-10 популярных эпизодов за текущий час")
    @ResponseStatus(HttpStatus.OK)
    public List<PopularContentDTO> findPopular() {
        return podcastService.findPopularEpisodes();
    }

    @PatchMapping("/{episodeId}")
    @Operation(summary = "Обновить эпизод")
    @ResponseStatus(HttpStatus.OK)
    public PodcastEpisodeDTO update(@PathVariable Long episodeId, @Valid @RequestBody PodcastEpisodeUpdateDTO dto) {
        return podcastService.updateEpisode(episodeId, dto);
    }

    @DeleteMapping("/{episodeId}")
    @Operation(summary = "Удалить эпизод")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long episodeId) {
        podcastService.deleteEpisode(episodeId);
    }
}
