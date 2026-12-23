package com.movieplatform.entity;

import com.movieplatform.enums.PersonRoleType;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;

@Entity
@Table(name = "people")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Person extends BaseEntity {

    @Column(name = "full_name", nullable = false, length = 120)
    private String fullName;

    @Column(name = "original_name", length = 120)
    private String originalName;

    @Enumerated(EnumType.STRING)
    @Column(name = "role_type", nullable = false, length = 20)
    private PersonRoleType roleType;

    @Column(name = "portrait_url", length = 2048)
    private String portraitUrl;

    @Column(name = "nationality", length = 80)
    private String nationality;

    @Column(name = "birth_date")
    private LocalDate birthDate;

    @Column(name = "biography", columnDefinition = "TEXT")
    private String biography;
}
