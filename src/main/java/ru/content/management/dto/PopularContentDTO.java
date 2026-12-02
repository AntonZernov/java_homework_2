package ru.content.management.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import ru.content.management.model.ContentType;

@Data
public class PopularContentDTO {
    private int rank;
    private ContentType contentType;
    private Long contentId;
    private String title;
}