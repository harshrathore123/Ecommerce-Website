package com.authservice.repository;

import com.authservice.entity.AuthUser;
import com.authservice.entity.RefreshToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface RefreshTokenRepository extends JpaRepository<RefreshToken,Long> {
    Optional<RefreshToken> findByTokenHash(String tokenHash);
    void deleteByAuthUser(AuthUser authUser);
    List<RefreshToken> findByAuthUserAndRevokedFalse(AuthUser authUser);
}
