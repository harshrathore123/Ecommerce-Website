
package com.authservice.service;

import com.authservice.client.EmailClient;
import com.authservice.dto.EmailRequest;
import com.authservice.entity.AuthUser;
import com.authservice.entity.PasswordResetOtp;
import com.authservice.repository.AuthUserRepository;
import com.authservice.repository.PasswordResetOtpRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class PasswordResetOtpService {

    private final PasswordResetOtpRepository passwordResetOtpRepository;
    private final AuthUserRepository authUserRepository;
    private final EmailClient emailClient;

    private static final int MAX_ATTEMPTS = 3;

    @Value("${app.otp.secret}")
    private String otpSecret;

    private final SecureRandom random = new SecureRandom();

    public String generateOtp() {
        return String.format("%06d", random.nextInt(1000000));
    }

    public String hashOtp(String otp) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");

            SecretKeySpec secretKey = new SecretKeySpec(
                    otpSecret.getBytes(StandardCharsets.UTF_8),
                    "HmacSHA256"
            );

            mac.init(secretKey);

            byte[] hashBytes = mac.doFinal(
                    otp.getBytes(StandardCharsets.UTF_8)
            );

            return Base64.getEncoder().encodeToString(hashBytes);

        } catch (Exception e) {
            throw new IllegalStateException("OTP hashing failed", e);
        }
    }

    public String createAndSaveOtp(String email) {

        Optional<AuthUser> checkEmail =
                authUserRepository.findByEmail(email);

        if (checkEmail.isEmpty()) {
            return null;
        }

        // Revoke previous active OTPs
        List<PasswordResetOtp> oldOtps =
                passwordResetOtpRepository
                        .findByEmailAndRevokedFalseAndVerifiedFalse(email);

        for (PasswordResetOtp oldOtp : oldOtps) {
            oldOtp.setRevoked(true);
        }

        passwordResetOtpRepository.saveAll(oldOtps);

        // Generate new OTP
        String otp = generateOtp();
        String otpHash = hashOtp(otp);

        PasswordResetOtp resetOtp = new PasswordResetOtp();
        LocalDateTime now = LocalDateTime.now();

        resetOtp.setEmail(email);
        resetOtp.setOtpHash(otpHash);
        resetOtp.setExpiryTime(now.plusMinutes(5));
        resetOtp.setAttempts(0);
        resetOtp.setVerified(false);
        resetOtp.setCreatedAt(now);
        resetOtp.setRevoked(false);

        passwordResetOtpRepository.save(resetOtp);

        // Send OTP through Email Service
        EmailRequest emailRequest = new EmailRequest();
        emailRequest.setTo(email);
        emailRequest.setSubject("Password Reset OTP");

        emailRequest.setBody(
                "Your password reset OTP is: " + otp
                        + "\n\nThis OTP is valid for 5 minutes."
                        + "\nPlease do not share this OTP with anyone."
        );

        emailClient.sendMail(emailRequest);

        return otp;
    }

    public void incrementFailedAttempts(PasswordResetOtp otp) {

        otp.setAttempts(otp.getAttempts() + 1);

        if (otp.getAttempts() >= MAX_ATTEMPTS) {
            otp.setRevoked(true);
        }

        passwordResetOtpRepository.save(otp);
    }

    public boolean verifyOtp(String email, String enteredOtp) {

        Optional<PasswordResetOtp> optionalOtp =
                passwordResetOtpRepository
                        .findTopByEmailOrderByCreatedAtDesc(email);

        if (optionalOtp.isEmpty()) {
            return false;
        }

        PasswordResetOtp otpRecord = optionalOtp.get();

        if (otpRecord.isRevoked() || otpRecord.isVerified()) {
            return false;
        }

        if (enteredOtp == null || !enteredOtp.matches("\\d{6}")) {
            return false;
        }

        // Check expiry
        if (otpRecord.getExpiryTime().isBefore(LocalDateTime.now())) {
            otpRecord.setRevoked(true);
            passwordResetOtpRepository.save(otpRecord);
            return false;
        }

        // Check maximum attempts
        if (otpRecord.getAttempts() >= MAX_ATTEMPTS) {
            otpRecord.setRevoked(true);
            passwordResetOtpRepository.save(otpRecord);
            return false;
        }

        String enteredOtpHash = hashOtp(enteredOtp);

        // Secure hash comparison
        boolean isValid = MessageDigest.isEqual(
                enteredOtpHash.getBytes(StandardCharsets.UTF_8),
                otpRecord.getOtpHash().getBytes(StandardCharsets.UTF_8)
        );

        if (!isValid) {
            incrementFailedAttempts(otpRecord);
            return false;
        }

        otpRecord.setVerified(true);
        passwordResetOtpRepository.save(otpRecord);

        return true;
    }
}
