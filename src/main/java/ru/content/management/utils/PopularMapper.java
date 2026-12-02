package ru.content.management.utils;

import lombok.experimental.UtilityClass;
import ru.content.management.dto.PopularContentDTO;
import ru.content.management.model.ContentType;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@UtilityClass
public class PopularMapper {

    public List<PopularContentDTO> toPopular(ContentType contentType,
                                             List<Long> ids,
                                             Map<Long, String> titlesById) {
        List<PopularContentDTO> result = new ArrayList<>(ids.size());
        for (Long id : ids) {
            String title = titlesById.get(id);
            if (title == null) {
                continue;
            }

            PopularContentDTO dto = new PopularContentDTO();
            dto.setRank(result.size() + 1);
            dto.setContentType(contentType);
            dto.setContentId(id);
            dto.setTitle(title);
            result.add(dto);
        }
        return result;
    }
}
