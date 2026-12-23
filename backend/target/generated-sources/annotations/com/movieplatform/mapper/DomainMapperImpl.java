package com.movieplatform.mapper;

import com.movieplatform.dto.response.AuthResponses;
import com.movieplatform.dto.response.CatalogResponses;
import com.movieplatform.entity.Country;
import com.movieplatform.entity.Episode;
import com.movieplatform.entity.Film;
import com.movieplatform.entity.Genre;
import com.movieplatform.entity.Person;
import com.movieplatform.entity.StreamingSource;
import com.movieplatform.entity.Subtitle;
import com.movieplatform.entity.Topic;
import com.movieplatform.entity.User;
import java.util.UUID;
import javax.annotation.processing.Generated;
import org.springframework.stereotype.Component;

@Generated(
    value = "org.mapstruct.ap.MappingProcessor",
    date = "2026-12-23T11:12:25+0700",
    comments = "version: 1.6.3, compiler: javac, environment: Java 21.0.10 (Oracle Corporation)"
)
@Component
public class DomainMapperImpl implements DomainMapper {

    @Override
    public AuthResponses.UserProfileResponse toUserProfileResponse(User user) {
        if ( user == null ) {
            return null;
        }

        AuthResponses.UserProfileResponse.UserProfileResponseBuilder userProfileResponse = AuthResponses.UserProfileResponse.builder();

        userProfileResponse.id( user.getId() );
        userProfileResponse.keycloakId( user.getKeycloakId() );
        userProfileResponse.email( user.getEmail() );
        userProfileResponse.firstName( user.getFirstName() );
        userProfileResponse.lastName( user.getLastName() );
        userProfileResponse.avatarUrl( user.getAvatarUrl() );
        userProfileResponse.gender( user.getGender() );
        userProfileResponse.role( user.getRole() );
        userProfileResponse.accountStatus( user.getAccountStatus() );
        userProfileResponse.isMuted( user.getIsMuted() );
        userProfileResponse.mutedUntil( user.getMutedUntil() );
        userProfileResponse.createdAt( user.getCreatedAt() );
        userProfileResponse.updatedAt( user.getUpdatedAt() );

        userProfileResponse.fullName( user.getFullName() );

        return userProfileResponse.build();
    }

    @Override
    public CatalogResponses.TaxonomyResponse toGenreResponse(Genre genre) {
        if ( genre == null ) {
            return null;
        }

        CatalogResponses.TaxonomyResponse.TaxonomyResponseBuilder taxonomyResponse = CatalogResponses.TaxonomyResponse.builder();

        taxonomyResponse.id( genre.getId() );
        taxonomyResponse.name( genre.getName() );
        taxonomyResponse.slug( genre.getSlug() );
        taxonomyResponse.description( genre.getDescription() );
        taxonomyResponse.displayOrder( genre.getDisplayOrder() );
        taxonomyResponse.isHidden( genre.getIsHidden() );

        return taxonomyResponse.build();
    }

    @Override
    public CatalogResponses.TaxonomyResponse toCountryResponse(Country country) {
        if ( country == null ) {
            return null;
        }

        CatalogResponses.TaxonomyResponse.TaxonomyResponseBuilder taxonomyResponse = CatalogResponses.TaxonomyResponse.builder();

        taxonomyResponse.id( country.getId() );
        taxonomyResponse.name( country.getName() );
        taxonomyResponse.slug( country.getSlug() );
        taxonomyResponse.description( country.getDescription() );
        taxonomyResponse.displayOrder( country.getDisplayOrder() );
        taxonomyResponse.isHidden( country.getIsHidden() );

        return taxonomyResponse.build();
    }

    @Override
    public CatalogResponses.TaxonomyResponse toTopicResponse(Topic topic) {
        if ( topic == null ) {
            return null;
        }

        CatalogResponses.TaxonomyResponse.TaxonomyResponseBuilder taxonomyResponse = CatalogResponses.TaxonomyResponse.builder();

        taxonomyResponse.id( topic.getId() );
        taxonomyResponse.name( topic.getName() );
        taxonomyResponse.slug( topic.getSlug() );
        taxonomyResponse.description( topic.getDescription() );
        taxonomyResponse.displayOrder( topic.getDisplayOrder() );
        taxonomyResponse.isHidden( topic.getIsHidden() );

        return taxonomyResponse.build();
    }

    @Override
    public CatalogResponses.PersonResponse toPersonResponse(Person person) {
        if ( person == null ) {
            return null;
        }

        CatalogResponses.PersonResponse.PersonResponseBuilder personResponse = CatalogResponses.PersonResponse.builder();

        personResponse.id( person.getId() );
        personResponse.fullName( person.getFullName() );
        personResponse.originalName( person.getOriginalName() );
        personResponse.roleType( person.getRoleType() );
        personResponse.portraitUrl( person.getPortraitUrl() );
        personResponse.nationality( person.getNationality() );
        personResponse.birthDate( person.getBirthDate() );
        personResponse.biography( person.getBiography() );

        return personResponse.build();
    }

    @Override
    public CatalogResponses.StreamingSourceResponse toStreamingSourceResponse(StreamingSource source) {
        if ( source == null ) {
            return null;
        }

        CatalogResponses.StreamingSourceResponse.StreamingSourceResponseBuilder streamingSourceResponse = CatalogResponses.StreamingSourceResponse.builder();

        streamingSourceResponse.filmId( sourceFilmId( source ) );
        streamingSourceResponse.episodeId( sourceEpisodeId( source ) );
        streamingSourceResponse.id( source.getId() );
        streamingSourceResponse.audioVersion( source.getAudioVersion() );
        streamingSourceResponse.serverLabel( source.getServerLabel() );
        streamingSourceResponse.streamUrl( source.getStreamUrl() );
        streamingSourceResponse.qualityTier( source.getQualityTier() );
        streamingSourceResponse.priorityOrder( source.getPriorityOrder() );
        streamingSourceResponse.isActive( source.getIsActive() );

        return streamingSourceResponse.build();
    }

    @Override
    public CatalogResponses.SubtitleResponse toSubtitleResponse(Subtitle subtitle) {
        if ( subtitle == null ) {
            return null;
        }

        CatalogResponses.SubtitleResponse.SubtitleResponseBuilder subtitleResponse = CatalogResponses.SubtitleResponse.builder();

        subtitleResponse.filmId( subtitleFilmId( subtitle ) );
        subtitleResponse.episodeId( subtitleEpisodeId( subtitle ) );
        subtitleResponse.id( subtitle.getId() );
        subtitleResponse.languageLabel( subtitle.getLanguageLabel() );
        subtitleResponse.fileUrl( subtitle.getFileUrl() );
        subtitleResponse.format( subtitle.getFormat() );
        subtitleResponse.isDefault( subtitle.getIsDefault() );

        return subtitleResponse.build();
    }

    private UUID sourceFilmId(StreamingSource streamingSource) {
        Film film = streamingSource.getFilm();
        if ( film == null ) {
            return null;
        }
        return film.getId();
    }

    private UUID sourceEpisodeId(StreamingSource streamingSource) {
        Episode episode = streamingSource.getEpisode();
        if ( episode == null ) {
            return null;
        }
        return episode.getId();
    }

    private UUID subtitleFilmId(Subtitle subtitle) {
        Film film = subtitle.getFilm();
        if ( film == null ) {
            return null;
        }
        return film.getId();
    }

    private UUID subtitleEpisodeId(Subtitle subtitle) {
        Episode episode = subtitle.getEpisode();
        if ( episode == null ) {
            return null;
        }
        return episode.getId();
    }
}
