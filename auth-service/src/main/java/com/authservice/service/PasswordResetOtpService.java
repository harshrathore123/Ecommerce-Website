package com.authservice.service;

import com.authservice.entity.PasswordResetOtp;
import com.authservice.repository.PasswordResetOtpRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;

@Service
@RequiredArgsConstructor
public class PasswordResetOtpService {

    private final PasswordResetOtpRepository passwordResetOtpRepository;

    private final SecureRandom random = new SecureRandom();

    public String generateOtp(){
        return String.format("%06d",random.nextInt(1000000));
    }

    public String hashOtp(String otp){
        try{
            MessageDigest digest =  MessageDigest.getInstance("SHA-256");
            byte[] hashBytes = digest.digest(otp.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(hashBytes);
        }
        catch(NoSuchAlgorithmException e){
            throw new IllegalStateException("SHA-256 algorithm not available",e);
        }
    }

    public String createAndSaveOtp(String email){
        String otp = generateOtp() ;
        String otpHash = hashOtp(otp);

        PasswordResetOtp resetOtp = new PasswordResetOtp();
        LocalDateTime now = LocalDateTime.now();

        resetOtp.setEmail(email);
        resetOtp.setOtpHash(otpHash);
        resetOtp.setExpiryTime(now.plusMinutes(5));
        resetOtp.setAttempts(0);
        resetOtp.setVerified(false);
        resetOtp.setCreatedAt(now);

        passwordResetOtpRepository.save(resetOtp);
        return otp;
    }
}
