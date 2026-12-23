package com.movieplatform.mapper;

import com.movieplatform.dto.response.AuthResponses;
import com.movieplatform.dto.response.CatalogResponses;
import com.movieplatform.entity.*;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface DomainMapper {

    @Mapping(target = "fullName", expression = "java(user.getFullName())")
    AuthResponses.UserProfileResponse toUserProfileResponse(User user);

    @Mapping(target = "filmCount", ignore = true)
    CatalogResponses.TaxonomyResponse toGenreResponse(Genre genre);

    @Mapping(target = "filmCount", ignore = true)
    CatalogResponses.TaxonomyResponse toCountryResponse(Country country);

    @Mapping(target = "filmCount", ignore = true)
    CatalogResponses.TaxonomyResponse toTopicResponse(Topic topic);

    @Mapping(target = "filmCount", ignore = true)
    CatalogResponses.PersonResponse toPersonResponse(Person person);

    @Mapping(target = "filmId", source = "film.id")
    @Mapping(target = "episodeId", source = "episode.id")
    CatalogResponses.StreamingSourceResponse toStreamingSourceResponse(StreamingSource source);

    @Mapping(target = "filmId", source = "film.id")
    @Mapping(target = "episodeId", source = "episode.id")
    CatalogResponses.SubtitleResponse toSubtitleResponse(Subtitle subtitle);
}
