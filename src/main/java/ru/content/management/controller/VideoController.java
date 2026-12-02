package ru.content.management.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ru.content.management.dto.PopularContentDTO;
import ru.content.management.dto.VideoCreateDTO;
import ru.content.management.dto.VideoDTO;
import ru.content.management.dto.VideoUpdateDTO;
import ru.content.management.model.ContentType;
import ru.content.management.service.PopularityService;
import ru.content.management.service.VideoService;

import java.time.LocalTime;
import java.util.List;

@RestController
@RequestMapping("/videos")
@Tag(name = "Video", description = "API для управления видео")
@RequiredArgsConstructor
public class VideoController {

    private final VideoService videoService;
    private final PopularityService popularityService;

    @GetMapping
    @Operation(summary = "Поиск видео")
    @ResponseStatus(HttpStatus.OK)
    public List<VideoDTO> find(
            @RequestParam(required = false) @Size(max = 255) String title,
            @RequestParam(required = false) @Size(max = 1024) String url,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime durationFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime durationTo) {
        List<VideoDTO> videos = videoService.find(title, url, durationFrom, durationTo);
        videos.forEach(video -> popularityService.recordView(ContentType.VIDEO, video.getId()));
        return videos;
    }

    @GetMapping("/{id}")
    @Operation(summary = "Получить видео по ID")
    @ResponseStatus(HttpStatus.OK)
    public VideoDTO findById(@PathVariable Long id) {
        VideoDTO video = videoService.findById(id);
        popularityService.recordView(ContentType.VIDEO, video.getId());
        return video;
    }

    @GetMapping("/popular")
    @Operation(summary = "Топ-10 популярных видео за текущий час")
    @ResponseStatus(HttpStatus.OK)
    public List<PopularContentDTO> findPopular() {
        return videoService.findPopular();
    }

    @PostMapping
    @Operation(summary = "Создать видео")
    @ResponseStatus(HttpStatus.CREATED)
    public VideoDTO create(@Valid @RequestBody VideoCreateDTO dto) {
        return videoService.create(dto);
    }

    @PatchMapping("/{id}")
    @Operation(summary = "Обновить видео")
    @ResponseStatus(HttpStatus.OK)
    public VideoDTO update(@PathVariable Long id, @Valid @RequestBody VideoUpdateDTO dto) {
        return videoService.update(id, dto);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Удалить видео")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        videoService.delete(id);
    }
}
