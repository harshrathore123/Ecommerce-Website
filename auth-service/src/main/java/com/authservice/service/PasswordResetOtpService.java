package com.authservice.service;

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
    private static final int MAX_ATTEMPTS = 3;

    @Value("${app.otp.secret}")
    private String otpSecret;

    private final SecureRandom random = new SecureRandom();

    public String generateOtp(){
        return String.format("%06d",random.nextInt(1000000));
    }

    public String hashOtp(String otp){
        try{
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
        }
        catch(Exception e){
            throw new IllegalStateException("HMAC hashing failed",e);
        }
    }

    public String createAndSaveOtp(String email){

        Optional<AuthUser> checkEmail = this.authUserRepository.findByEmail(email);
        if(checkEmail.isEmpty()){
            return null;
        }

        List<PasswordResetOtp> oldOtps = passwordResetOtpRepository.findByEmailAndRevokedFalseAndVerifiedFalse(email);
        for(PasswordResetOtp oldOtp : oldOtps){
            oldOtp.setRevoked(true);
        }

        passwordResetOtpRepository.saveAll(oldOtps);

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

    public void incrementFailedAttempts(PasswordResetOtp otp){
        otp.setAttempts(otp.getAttempts()+1);
        if(otp.getAttempts()>=MAX_ATTEMPTS){
            otp.setRevoked(true);
        }
        passwordResetOtpRepository.save(otp);
    }
}
