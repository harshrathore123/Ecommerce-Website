package com.authservice.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Setter
@Getter
@Entity
@Table(name = "password_reset_otps")
public class PasswordResetOtp {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String email;

    @Column(nullable = false)
    private String otpHash;

    @Column(nullable = false)
    private LocalDateTime expiryTime;

    private int attempts = 0;

    private boolean verified = false;

    @Column(nullable = false)
    private LocalDateTime createdAt;

<<<<<<< HEAD
=======
    @Column(nullable = false)
>>>>>>> feature/email-service
    private boolean revoked = false;
}
