package ru.content.management.service;

import ru.content.management.dto.ArticleCreateDTO;
import ru.content.management.dto.ArticleDTO;
import ru.content.management.dto.ArticleUpdateDTO;
import ru.content.management.dto.PopularContentDTO;

import java.util.List;

public interface ArticleService {
    List<ArticleDTO> find(String title, String author);
    ArticleDTO findById(Long id);
    List<PopularContentDTO> findPopular();
    ArticleDTO create(ArticleCreateDTO dto);
    ArticleDTO update(Long id, ArticleUpdateDTO dto);
    void delete(Long id);
}
