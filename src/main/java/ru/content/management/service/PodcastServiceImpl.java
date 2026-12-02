package ru.content.management.service;

import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import ru.content.management.dto.PodcastCreateDTO;
import ru.content.management.dto.PodcastDTO;
import ru.content.management.dto.PodcastEpisodeCreateDTO;
import ru.content.management.dto.PodcastEpisodeDTO;
import ru.content.management.dto.PodcastEpisodeUpdateDTO;
import ru.content.management.dto.PodcastUpdateDTO;
import ru.content.management.dto.PopularContentDTO;
import ru.content.management.entity.Podcast;
import ru.content.management.entity.PodcastEpisode;
import ru.content.management.exception.EntityNotFoundException;
import ru.content.management.model.ContentType;
import ru.content.management.repository.PodcastEpisodeRepository;
import ru.content.management.repository.PodcastRepository;
import ru.content.management.utils.PodcastEpisodeMapper;
import ru.content.management.utils.PodcastMapper;
import ru.content.management.utils.PopularMapper;
import ru.content.management.utils.SpecificationUtils;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PodcastServiceImpl implements PodcastService {

    private final PodcastRepository podcastRepository;
    private final PodcastEpisodeRepository podcastEpisodeRepository;
    private final PopularityService popularityService;
    private static final String PODCASTS = "podcasts";
    private static final String EPISODES = "episodes";

    @Override
    @Cacheable(cacheNames = PODCASTS, key = "'find:' + (#title ?: '')")
    public List<PodcastDTO> find(String title) {
        Specification<Podcast> spec = Specification.where(null);

        if (StringUtils.hasText(title)) {
            spec = spec.and(SpecificationUtils.buildLikeSpec(title, "title"));
        }

        return podcastRepository.findAll(spec).stream()
                .map(PodcastMapper::toDTO)
                .collect(Collectors.toList());
    }

    @Override
    @Cacheable(cacheNames = PODCASTS, key = "#id")
    public PodcastDTO findById(Long id) {
        return podcastRepository.findById(id)
                .map(PodcastMapper::toDTO)
                .orElseThrow(() -> new EntityNotFoundException("Подкаст не найден"));
    }

    @Override
    public List<PopularContentDTO> findPopular() {
        List<Long> ids = popularityService.findTopIds(ContentType.PODCAST);
        if (ids.isEmpty()) {
            return List.of();
        }

        Map<Long, String> titles = podcastRepository.findAllById(ids).stream()
                .collect(Collectors.toMap(Podcast::getId, Podcast::getTitle));

        return PopularMapper.toPopular(ContentType.PODCAST, ids, titles);
    }

    @Override
    @CacheEvict(cacheNames = PODCASTS, allEntries = true)
    public PodcastDTO create(PodcastCreateDTO dto) {
        Podcast podcast = PodcastMapper.toEntityCreate(dto);
        return PodcastMapper.toDTO(podcastRepository.save(podcast));
    }

    @Override
    @CacheEvict(cacheNames = PODCASTS, allEntries = true)
    public PodcastDTO update(Long id, PodcastUpdateDTO dto) {
        Podcast existing = podcastRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Подкаст для редактирования не найден"));
        PodcastMapper.updateEntity(dto, existing);
        return PodcastMapper.toDTO(podcastRepository.save(existing));
    }

    @Override
    @CacheEvict(cacheNames = PODCASTS, allEntries = true)
    public void delete(Long id) {
        if (!podcastRepository.existsById(id)) {
            throw new EntityNotFoundException("Подкаст для удаления не найден");
        }

        List<Long> episodeIds = podcastEpisodeRepository.findByPodcastId(id).stream()
                .map(PodcastEpisode::getId)
                .collect(Collectors.toList());

        podcastRepository.deleteById(id);

        episodeIds.forEach(episodeId -> popularityService.remove(ContentType.EPISODE, episodeId));
        popularityService.remove(ContentType.PODCAST, id);
    }

    @Override
    @Cacheable(cacheNames = EPISODES,
            key = "'find:' + #podcastId + ':' + (#episodeNumber ?: '') + ':' + (#title ?: '')")
    public List<PodcastEpisodeDTO> findEpisodesByPodcastId(Long podcastId, Integer episodeNumber, String title) {
        Specification<PodcastEpisode> spec = Specification.where(
                (root, query, criteriaBuilder) -> criteriaBuilder.equal(root.get("podcastId"), podcastId)
        );

        if (episodeNumber != null) {
            spec = spec.and((root, query, criteriaBuilder) ->
                    criteriaBuilder.equal(root.get("episodeNumber"), episodeNumber));
        }

        if (StringUtils.hasText(title)) {
            spec = spec.and(SpecificationUtils.buildLikeSpec(title, "title"));
        }

        return podcastEpisodeRepository.findAll(spec).stream()
                .map(PodcastEpisodeMapper::toDTO)
                .collect(Collectors.toList());
    }

    @Override
    @CacheEvict(cacheNames = EPISODES, allEntries = true)
    public PodcastEpisodeDTO addEpisode(Long podcastId, PodcastEpisodeCreateDTO dto) {
        if (!podcastRepository.existsById(podcastId)) {
            throw new EntityNotFoundException("Подкаст не найден");
        }

        PodcastEpisode episode = PodcastEpisodeMapper.toEntityCreate(dto);
        episode.setPodcastId(podcastId);
        return PodcastEpisodeMapper.toDTO(podcastEpisodeRepository.save(episode));
    }

    @Override
    @Cacheable(cacheNames = EPISODES, key = "#episodeId")
    public PodcastEpisodeDTO findEpisodeById(Long episodeId) {
        return podcastEpisodeRepository.findById(episodeId)
                .map(PodcastEpisodeMapper::toDTO)
                .orElseThrow(() -> new EntityNotFoundException("Эпизод не найден"));
    }

    @Override
    public List<PopularContentDTO> findPopularEpisodes() {
        List<Long> ids = popularityService.findTopIds(ContentType.EPISODE);
        if (ids.isEmpty()) {
            return List.of();
        }

        Map<Long, String> titles = podcastEpisodeRepository.findAllById(ids).stream()
                .collect(Collectors.toMap(PodcastEpisode::getId, PodcastEpisode::getTitle));

        return PopularMapper.toPopular(ContentType.EPISODE, ids, titles);
    }

    @Override
    @CacheEvict(cacheNames = EPISODES, allEntries = true)
    public PodcastEpisodeDTO updateEpisode(Long episodeId, PodcastEpisodeUpdateDTO dto) {
        PodcastEpisode existing = podcastEpisodeRepository.findById(episodeId)
                .orElseThrow(() -> new EntityNotFoundException("Эпизод для редактирования не найден"));
        PodcastEpisodeMapper.updateEntity(dto, existing);
        return PodcastEpisodeMapper.toDTO(podcastEpisodeRepository.save(existing));
    }

    @Override
    @CacheEvict(cacheNames = EPISODES, allEntries = true)
    public void deleteEpisode(Long episodeId) {
        if (!podcastEpisodeRepository.existsById(episodeId)) {
            throw new EntityNotFoundException("Эпизод для удаления не найден");
        }
        podcastEpisodeRepository.deleteById(episodeId);
        popularityService.remove(ContentType.EPISODE, episodeId);
    }
}
