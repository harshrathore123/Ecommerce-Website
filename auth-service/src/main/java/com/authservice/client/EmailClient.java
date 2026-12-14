package com.authservice.client;

import com.authservice.dto.EmailRequest;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name="email-service")
public interface EmailClient {
    @PostMapping("/api/email/send")
    ResponseEntity<String> sendMail(@RequestBody EmailRequest emailRequest);
}
