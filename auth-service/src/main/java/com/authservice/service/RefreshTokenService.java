package com.authservice.service;

import com.authservice.dto.RefreshTokenResult;
import com.authservice.entity.AuthUser;
import com.authservice.entity.RefreshToken;
import com.authservice.exception.InvalidRefreshTokenException;
import com.authservice.repository.RefreshTokenRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class RefreshTokenService {
    private final RefreshTokenRepository refreshTokenRepository;

    public String generateRefreshToken(){
        SecureRandom secureRandom = new SecureRandom();

        byte[] randomBytes = new byte[64];
        secureRandom.nextBytes(randomBytes);

        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(randomBytes);
    }

    public String hashToken(String token){
        try{
            MessageDigest messageDigest = MessageDigest.getInstance("SHA-256");

            byte[] hashedBytes = messageDigest.digest(
                    token.getBytes(java.nio.charset.StandardCharsets.UTF_8)
            );

            return Base64.getUrlEncoder()
                    .withoutPadding().encodeToString(hashedBytes);
        }
        catch(NoSuchAlgorithmException e){
            throw new IllegalStateException("SHA-256 algorithm not available",e);
        }
    }

    public RefreshTokenResult createRefreshToken(AuthUser authUser){
        String rawToken = generateRefreshToken();
        String tokenHash = hashToken(rawToken);

        LocalDateTime expiryDate = LocalDateTime.now().plusDays(7);

        RefreshToken refreshToken = new RefreshToken();

        refreshToken.setAuthUser(authUser);
        refreshToken.setTokenHash(tokenHash);
        refreshToken.setExpiryDate(expiryDate);
        refreshToken.setRevoked(false);

        RefreshToken savedToken = refreshTokenRepository.save(refreshToken);
        return new RefreshTokenResult(rawToken,savedToken);
    }


    public RefreshToken verifyRefreshToken(String rawToken) {

        // Step 1: Hash raw token
        String hashedToken = hashToken(rawToken);

        // Step 2: Find token in database
        Optional<RefreshToken> optionalToken =
                refreshTokenRepository.findByTokenHash(hashedToken);

        // Step 3: Check token existence
        RefreshToken refreshToken = optionalToken.orElseThrow(
                () -> new InvalidRefreshTokenException("Invalid refresh token")
        );

        // Step 4: Check revoked status
        if (refreshToken.isRevoked()) {
            throw new InvalidRefreshTokenException("Refresh token has been revoked");
        }

        // Step 5: Check expiry
        if (!refreshToken.getExpiryDate().isAfter(LocalDateTime.now())) {
            throw new InvalidRefreshTokenException("Refresh token has expired");
        }

        // Step 6: Return valid token
        return refreshToken;
    }

    public void revokeRefreshToken(RefreshToken refreshToken){
        refreshToken.setRevoked(true);
        refreshTokenRepository.save(refreshToken);
    }

    public void revokeAllRefreshTokens(AuthUser authUser){
        List<RefreshToken> refreshToken = refreshTokenRepository.findByAuthUserAndRevokedFalse(authUser);
        for(RefreshToken refresh: refreshToken){
            refresh.setRevoked(true);
        }

        refreshTokenRepository.saveAll(refreshToken);
    }

}
