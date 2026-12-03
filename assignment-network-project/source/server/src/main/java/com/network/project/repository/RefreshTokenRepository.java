package com.network.project.repository;

import com.network.project.entity.RefreshToken;
import com.network.project.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Repository
public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {
    Optional<RefreshToken> findByTokenHash(String tokenHash);
    void deleteByUser(User user);
    boolean existsByUserIdAndRevokedFalseAndExpiresAtAfter(Long userId, Instant now);
    List<RefreshToken> findByUserIdAndRevokedFalse(Long userId);
}
