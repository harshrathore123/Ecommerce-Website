package com.authservice.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;

@RestController
public class TestController {

    @GetMapping("/api/test/protected")
    public String protectedApi(@AuthenticationPrincipal Jwt jwt){
        String userId = jwt.getSubject();
        String email = jwt.getClaimAsString("email");

        return "USER ID: " + userId + ", Email: " + email;
    }
}
