package com.parallaxa.api.repository;

import com.parallaxa.api.entity.FaceProfile;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface FaceProfileRepository extends JpaRepository<FaceProfile, Long> {
    Optional<FaceProfile> findByUserId(String userId);
}
