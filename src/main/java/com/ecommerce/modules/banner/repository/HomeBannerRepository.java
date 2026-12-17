package com.ecommerce.modules.banner.repository;

import com.ecommerce.modules.banner.entity.BannerPlacementType;
import com.ecommerce.modules.banner.entity.HomeBanner;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;

@Repository
public interface HomeBannerRepository extends JpaRepository<HomeBanner, Long> {

    List<HomeBanner> findAllByOrderByPlacementTypeAscDisplayOrderAscIdAsc();

    @Query("SELECT b FROM HomeBanner b WHERE b.active = true " +
           "AND (b.startsAt IS NULL OR b.startsAt <= :now) " +
           "AND (b.endsAt IS NULL OR b.endsAt >= :now) " +
           "ORDER BY b.displayOrder ASC, b.id ASC")
    List<HomeBanner> findLiveBanners(@Param("now") Instant now);

    List<HomeBanner> findByPlacementTypeAndActiveTrueOrderByDisplayOrderAscIdAsc(BannerPlacementType placementType);
}
