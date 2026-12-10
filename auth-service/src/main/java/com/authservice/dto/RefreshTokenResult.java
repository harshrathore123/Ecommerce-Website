package com.authservice.dto;

import com.authservice.entity.RefreshToken;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class RefreshTokenResult {

    private String rawToken;
    private RefreshToken refreshToken;
}
