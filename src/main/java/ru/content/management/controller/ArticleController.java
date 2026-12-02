package ru.content.management.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ru.content.management.dto.ArticleCreateDTO;
import ru.content.management.dto.ArticleDTO;
import ru.content.management.dto.ArticleUpdateDTO;
import ru.content.management.dto.PopularContentDTO;
import ru.content.management.model.ContentType;
import ru.content.management.service.ArticleService;
import ru.content.management.service.PopularityService;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/articles")
@Tag(name = "Article", description = "API для управления статьями")
public class ArticleController {

    private final ArticleService articleService;
    private final PopularityService popularityService;

    @GetMapping
    @Operation(summary = "Поиск статей")
    @ResponseStatus(HttpStatus.OK)
    public List<ArticleDTO> find(
            @RequestParam(required = false) @Size(max = 255) String title,
            @RequestParam(required = false) @Size(max = 150) String author) {
        List<ArticleDTO> articles = articleService.find(title, author);
        articles.forEach(article -> popularityService.recordView(ContentType.ARTICLE, article.getId()));
        return articles;
    }

    @GetMapping("/{id}")
    @Operation(summary = "Получить статью по ID")
    @ResponseStatus(HttpStatus.OK)
    public ArticleDTO findById(@PathVariable Long id) {
        ArticleDTO article = articleService.findById(id);
        popularityService.recordView(ContentType.ARTICLE, article.getId());
        return article;
    }

    @GetMapping("/popular")
    @Operation(summary = "Топ-10 популярных статей за текущий час")
    @ResponseStatus(HttpStatus.OK)
    public List<PopularContentDTO> findPopular() {
        return articleService.findPopular();
    }

    @PostMapping
    @Operation(summary = "Создать статью")
    @ResponseStatus(HttpStatus.CREATED)
    public ArticleDTO create(@Valid @RequestBody ArticleCreateDTO dto) {
        return articleService.create(dto);
    }

    @PatchMapping("/{id}")
    @Operation(summary = "Обновить статью")
    @ResponseStatus(HttpStatus.OK)
    public ArticleDTO update(@PathVariable Long id, @Valid @RequestBody ArticleUpdateDTO dto) {
        return articleService.update(id, dto);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Удалить статью")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        articleService.delete(id);
    }
}
