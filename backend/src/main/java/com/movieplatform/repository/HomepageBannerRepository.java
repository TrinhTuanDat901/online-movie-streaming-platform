package com.movieplatform.repository;

import com.movieplatform.entity.HomepageBanner;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface HomepageBannerRepository extends JpaRepository<HomepageBanner, UUID> {
    List<HomepageBanner> findByIsActiveTrueOrderByDisplayOrderAsc();
    List<HomepageBanner> findAllByOrderByDisplayOrderAsc();
}
