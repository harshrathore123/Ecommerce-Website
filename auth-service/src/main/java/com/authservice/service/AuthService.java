package com.authservice.service;

import com.authservice.client.EmailClient;
import com.authservice.client.UserServiceClient;
import com.authservice.dto.*;
import com.authservice.entity.AuthUser;
import com.authservice.entity.PasswordResetOtp;
import com.authservice.entity.RefreshToken;
import com.authservice.exception.EmailAlreadyExistsException;
import com.authservice.exception.InvalidCredentialsException;
import com.authservice.repository.AuthUserRepository;
import com.authservice.repository.PasswordResetOtpRepository;
import com.authservice.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserServiceClient userServiceClient;
    private final AuthUserRepository authUserRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;
    private final EmailClient emailClient;
    private final PasswordResetOtpService passwordResetOtpService;
    private final PasswordResetOtpRepository passwordResetOtpRepository;

    public UserResponse registerUser(RegisterRequest registerRequest){
        if(authUserRepository.findByEmail(registerRequest.getEmail()).isPresent()){
            throw new EmailAlreadyExistsException("Email already exists");
        }

        UserRequest userRequest = new UserRequest();
        userRequest.setName(registerRequest.getName());
        userRequest.setEmail(registerRequest.getEmail());

        UserResponse userData = userServiceClient.createUser(userRequest);
        AuthUser authUser = new AuthUser();

        authUser.setEmail(registerRequest.getEmail());
        authUser.setUserId(userData.getId());
        authUser.setPassword(passwordEncoder.encode(registerRequest.getPassword()));

        authUserRepository.save(authUser);
        return userData;
    }

    public LoginResponse loginUser(LoginRequest loginRequest){
        AuthUser authUser = authUserRepository.findByEmail(loginRequest.getEmail())
                .orElseThrow(() ->
                        new InvalidCredentialsException("Invalid email or password")
                );
        String password = loginRequest.getPassword();

        if (!passwordEncoder.matches(password, authUser.getPassword())) {
            throw new InvalidCredentialsException("Invalid email or password");
        }

        String token = jwtService.generateToken(
                authUser.getUserId(),
                authUser.getEmail()
        );

        RefreshTokenResult refreshTokenResult = refreshTokenService.createRefreshToken(authUser);

        LoginResponse loginResponse = new LoginResponse();
        loginResponse.setRefreshToken(refreshTokenResult.getRawToken());
        loginResponse.setId(authUser.getId());
        loginResponse.setUserId(authUser.getUserId());
        loginResponse.setEmail(authUser.getEmail());
        loginResponse.setToken(token);

        return loginResponse;
    }

    @Transactional
    public RefreshResponse refreshAccessToken(RefreshRequest request){

        // Step 1: Verify old refresh token
        RefreshToken oldRefreshToken = refreshTokenService.verifyRefreshToken(request.getRefreshToken());

        // Step 2: Revoke old refresh token
        refreshTokenService.revokeRefreshToken(oldRefreshToken);

        // Step 3: Get associated user
        AuthUser authUser = oldRefreshToken.getAuthUser();

        // Step 4: Generate new access token
        String accessToken = jwtService.generateToken(
                authUser.getUserId(),
                authUser.getEmail()
        );

        // Step 5: Generate new refresh token
        RefreshTokenResult newRefreshToken = refreshTokenService.createRefreshToken(authUser);

        // Step 6: Prepare response
        RefreshResponse refreshResponse = new RefreshResponse();
        refreshResponse.setAccessToken(accessToken);
        refreshResponse.setRefreshToken(newRefreshToken.getRawToken());

        return refreshResponse;

    }

    @Transactional
    public void logout(LogoutRequest request){
        // Step 1: Verify refresh Token
        RefreshToken refreshToken = refreshTokenService.verifyRefreshToken(request.getRefreshToken());

        // Step 2: Revoke refresh token
        refreshTokenService.revokeRefreshToken(refreshToken);
    }

    public boolean verifyPasswordResetOtp(String email,String otp){
        return passwordResetOtpService.verifyOtp(email,otp);
    }

    @Transactional
    public void forgotPassword(ForgotPasswordRequest request){
        String email = request.getEmail();

        boolean userExists = authUserRepository.findByEmail(email).isPresent();

        if(!userExists){
            return;
        }

        String otp = passwordResetOtpService.createAndSaveOtp(email);

        EmailRequest emailRequest = new EmailRequest();

        emailRequest.setTo(email);
        emailRequest.setSubject("Password Reset Otp");
        emailRequest.setBody("Your password reset OTP is: " + otp +
                            "\nThis OTP is valid for 5 minutes.");

        emailClient.sendMail(emailRequest);
    }

    @Transactional
    public void resetPassword(ResetPasswordRequest request){
        //Step 1: Check Password Confirmation
        if(!request.getNewPassword().equals(request.getConfirmPassword())){
            throw new IllegalArgumentException(
                    "New Password and confirm password do not match"
            );
        }

        //Step 2: Check User Exists
        AuthUser authUser = this.authUserRepository.findByEmail(request.getEmail())
                .orElseThrow(()->
                        new IllegalArgumentException(
                                "User not found"
                        ));

        //Step 3: Otp Verification
        PasswordResetOtp otpRecord = passwordResetOtpRepository.findTopByEmailOrderByCreatedAtDesc(
                request.getEmail()
        )
                .orElseThrow(()-> new IllegalArgumentException(
                        "Otp record not found"
                ));

        //Step 4: Check OTP Verified
        if(!otpRecord.isVerified()){
            throw new IllegalArgumentException(
                    "Otp is not verified"
            );
        }

        //Step 5: Check Otp revoked
        if(otpRecord.isRevoked()){
            throw new IllegalArgumentException(
                    "Otp has been revoked"
            );
        }

        //Step 6: Check Otp expiry
        if(otpRecord.getExpiryTime().isBefore(LocalDateTime.now())){
            throw new IllegalArgumentException(
                    "Otp has expired"
            );
        }

        //Step 7: Verify Request OTP
        String requestOtpHash = passwordResetOtpService.hashOtp(request.getOtp());

        if(!MessageDigest.isEqual(
                requestOtpHash.getBytes(StandardCharsets.UTF_8),
                otpRecord.getOtpHash().getBytes(StandardCharsets.UTF_8)
        )){
            throw new IllegalArgumentException(
                    "Invalid Otp"
            );
        }

        String encodePassword = passwordEncoder.encode(request.getNewPassword());
        authUser.setPassword(encodePassword);

        //Step 9: Save updated password
        authUserRepository.save(authUser);

        //Step 10: Revoke used OTP
        otpRecord.setRevoked(true);
        passwordResetOtpRepository.save(otpRecord);
    }

}
