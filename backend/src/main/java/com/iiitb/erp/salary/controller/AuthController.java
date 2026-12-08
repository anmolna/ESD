package com.iiitb.erp.salary.controller;

import com.iiitb.erp.salary.dto.AuthConfigResponse;
import com.iiitb.erp.salary.dto.AuthResponse;
import com.iiitb.erp.salary.dto.GoogleAuthRequest;
import com.iiitb.erp.salary.service.AuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @GetMapping("/api/health")
    public ResponseEntity<Map<String, String>> health() {
        return ResponseEntity.ok(Map.of("status", "UP", "module", "Use Case 4.4 - Employee Disburse Salary"));
    }

    @GetMapping("/api/auth/config")
    public ResponseEntity<AuthConfigResponse> getConfig() {
        return ResponseEntity.ok(authService.getOAuthConfig());
    }

    @PostMapping("/api/auth/google")
    public ResponseEntity<AuthResponse> authenticateWithGoogle(@RequestBody GoogleAuthRequest request) {
        return ResponseEntity.ok(authService.authenticateWithGoogle(request));
    }
}
