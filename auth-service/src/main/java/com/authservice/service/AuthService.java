package com.authservice.service;

import com.authservice.client.UserServiceClient;
import com.authservice.dto.*;
import com.authservice.entity.AuthUser;
import com.authservice.entity.RefreshToken;
import com.authservice.exception.EmailAlreadyExistsException;
import com.authservice.exception.InvalidCredentialsException;
import com.authservice.repository.AuthUserRepository;
import com.authservice.security.JwtService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserServiceClient userServiceClient;
    private final AuthUserRepository authUserRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;

    public AuthService(UserServiceClient userServiceClient, AuthUserRepository authUserRepository, PasswordEncoder passwordEncoder, JwtService jwtService, RefreshTokenService refreshTokenService) {
        this.userServiceClient = userServiceClient;
        this.authUserRepository = authUserRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.refreshTokenService = refreshTokenService;
    }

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

}
