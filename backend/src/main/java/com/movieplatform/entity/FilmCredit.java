package com.movieplatform.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "film_credits")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FilmCredit {

    @EmbeddedId
    private FilmCreditId id;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("filmId")
    @JoinColumn(name = "film_id", nullable = false)
    private Film film;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("personId")
    @JoinColumn(name = "person_id", nullable = false)
    private Person person;

    @Column(name = "character_name", length = 120)
    private String characterName;

    @Column(name = "billing_order", nullable = false)
    @Builder.Default
    private Integer billingOrder = 0;
}
