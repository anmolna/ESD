package com.iiitb.erp.salary.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class AuthResponse {
    private String token;
    private String tokenType;
    private long expiresInMs;
    private EmployeeResponse employee;
    private String googlePictureUrl;
}
