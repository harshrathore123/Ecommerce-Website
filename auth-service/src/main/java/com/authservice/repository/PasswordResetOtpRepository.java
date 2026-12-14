package com.authservice.repository;

import com.authservice.entity.PasswordResetOtp;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PasswordResetOtpRepository extends JpaRepository<PasswordResetOtp,Long> {
    Optional<PasswordResetOtp> findTopByEmailOrderByCreatedAtDesc(String email);
    List<PasswordResetOtp> findByEmailAndRevokedFalseAndVerifiedFalse(String email);
}
