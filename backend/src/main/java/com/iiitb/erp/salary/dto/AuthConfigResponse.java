package com.iiitb.erp.salary.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class AuthConfigResponse {
    private String googleClientId;
    private String redirectUri;
    private String oauthMode;
    private boolean configured;
    private String adminDepartmentName;
}
