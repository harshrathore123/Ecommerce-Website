package com.authservice.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Bean;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.util.Base64;

@Configuration
public class JwtConfig {

    @Bean
    public SecretKey jwtSecretKey(@Value("${jwt.secret}") String secret){
        byte[] keyBytes = Base64.getDecoder().decode(secret);
        return new SecretKeySpec(keyBytes,"HmacSHA256");
    }

    @Bean
    public JwtEncoder jwtEncoder(SecretKey jwtSecretKey){
        return new NimbusJwtEncoder(
                new ImmutableSecret<>(jwtSecretKey.getEncoded())
        );
    }

    @Bean
    public JwtDecoder jwtDecoder(SecretKey jwtSecretKey){
        return NimbusJwtDecoder.withSecretKey(jwtSecretKey)
                .macAlgorithm(MacAlgorithm.HS256)
                .build();
    }

//    @Bean
//    CommandLineRunner testJwtValidation(JwtDecoder jwtDecoder) {
//        return args -> {
//            String token = "eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiIxMSIsImV4cCI6MTc5NjExMzU0OCwiaWF0IjoxNzk2MDI3MTQ4LCJlbWFpbCI6ImhhcnNoMTIzQGdtYWlsLmNvbSJ9.yFiq12hkZPwFRTwmLnG45wKgHGgyI4EOCYg-fQYmhss";
//
//            var jwt = jwtDecoder.decode(token);
//
//            System.out.println("JWT Validation Successfully!");
//            System.out.println("User Id: " + jwt.getSubject());
//            System.out.println("Email: " + jwt.getClaimAsString("email"));
//        };
//    }
}
