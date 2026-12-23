package com.movieplatform.repository;

import com.movieplatform.entity.Topic;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TopicRepository extends JpaRepository<Topic, UUID> {
    List<Topic> findByIsHiddenFalseOrderByDisplayOrderAscNameAsc();
    List<Topic> findAllByOrderByDisplayOrderAscNameAsc();
    Optional<Topic> findBySlug(String slug);
    boolean existsBySlug(String slug);
    boolean existsByNameIgnoreCase(String name);
}
