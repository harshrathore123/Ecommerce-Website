    package com.authservice.controller;

    import com.authservice.dto.*;
    import com.authservice.service.AuthService;
    import jakarta.validation.Valid;
    import lombok.RequiredArgsConstructor;
    import org.springframework.http.HttpStatus;
    import org.springframework.http.ResponseEntity;
    import org.springframework.validation.BindingResult;
    import org.springframework.web.bind.annotation.PostMapping;
    import org.springframework.web.bind.annotation.RequestBody;
    import org.springframework.web.bind.annotation.RequestMapping;
    import org.springframework.web.bind.annotation.RestController;

    @RestController
    @RequiredArgsConstructor
    @RequestMapping("/api/auth")
    public class AuthController {

        private final AuthService authService;

        @PostMapping("/register")
        public ResponseEntity<?> registerUser(@Valid @RequestBody RegisterRequest registerRequest, BindingResult result){

            if(result.hasErrors()){
                String errorMessage = result.getFieldErrors()
                        .stream()
                        .map(error -> error.getField() + ": " + error.getDefaultMessage())
                        .findFirst()
                        .orElse("Invalid input");

                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorMessage);
            }

            UserResponse user = authService.registerUser(registerRequest);

            return ResponseEntity.status(HttpStatus.CREATED).body(user);
        }

        @PostMapping("/login")
        public ResponseEntity<?> loginUser(@Valid @RequestBody LoginRequest loginRequest){
            LoginResponse user = authService.loginUser(loginRequest);
            return ResponseEntity.status(HttpStatus.OK).body(user);
        }

        @PostMapping("/refresh")
        public ResponseEntity<RefreshResponse> refreshToken(
                @RequestBody RefreshRequest refreshRequest
        ){
            return ResponseEntity.ok(
                    authService.refreshAccessToken(refreshRequest)
            );
        }

        @PostMapping("/logout")
        public ResponseEntity<String> logout(
                @RequestBody LogoutRequest request
        ){
            authService.logout(request);
            return ResponseEntity.ok("Logout Successfully");
        }

        @PostMapping("/verify-otp")
        public ResponseEntity<String> verifyOtp(@Valid @RequestBody VerifyOtpRequest verifyOtpRequest){
            boolean verified = authService.verifyPasswordResetOtp(
                    verifyOtpRequest.getEmail(),
                    verifyOtpRequest.getOtp()
            );

            if(!verified){
                return ResponseEntity.badRequest().body("Invalid or expired OTP");
            }

            return ResponseEntity.ok("OTP Verified Successfully!");
        }

        @PostMapping("/forgot-password")
        public ResponseEntity<?> forgotPassword(
                @Valid @RequestBody ForgotPasswordRequest request
        ){
            System.out.println("FORGOT PASSWORD API HIT");
            authService.forgotPassword(request);
            return ResponseEntity.ok(
                    "If the email is registered, the password reset request will be processed."
            );
        }

        @PostMapping("/reset-password")
        public ResponseEntity<?> resetPasssword(@Valid @RequestBody ResetPasswordRequest request){
            try{
                authService.resetPassword(request);
                return ResponseEntity.ok(
                        "Password reset successfully!"
                );
            }
            catch(IllegalArgumentException e){
                return ResponseEntity.badRequest().body(
                        e.getMessage()
                );
            }
        }

    }
