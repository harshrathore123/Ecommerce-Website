package com.authservice.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class LoginResponse {
    private Long id;
    private Long userId;
    private String email;
    private String token;
    // This token is used for long live and for 7 days expiration
    // It is used for new access generate token
    private String refreshToken;
}
