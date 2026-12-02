package ru.content.management.service;

import ru.content.management.dto.PodcastCreateDTO;
import ru.content.management.dto.PodcastDTO;
import ru.content.management.dto.PodcastEpisodeCreateDTO;
import ru.content.management.dto.PodcastEpisodeDTO;
import ru.content.management.dto.PodcastEpisodeUpdateDTO;
import ru.content.management.dto.PodcastUpdateDTO;
import ru.content.management.dto.PopularContentDTO;
import java.util.List;

public interface PodcastService {
    List<PodcastDTO> find(String title);
    PodcastDTO findById(Long id);
    List<PopularContentDTO> findPopular();
    PodcastDTO create(PodcastCreateDTO dto);
    PodcastDTO update(Long id, PodcastUpdateDTO dto);
    void delete(Long id);

    List<PodcastEpisodeDTO> findEpisodesByPodcastId(Long podcastId, Integer episodeNumber, String title);
    PodcastEpisodeDTO addEpisode(Long podcastId, PodcastEpisodeCreateDTO dto);
    PodcastEpisodeDTO findEpisodeById(Long episodeId);
    List<PopularContentDTO> findPopularEpisodes();
    PodcastEpisodeDTO updateEpisode(Long episodeId, PodcastEpisodeUpdateDTO dto);
    void deleteEpisode(Long episodeId);
}
