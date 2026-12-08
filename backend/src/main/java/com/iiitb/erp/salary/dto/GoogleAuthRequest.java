package com.iiitb.erp.salary.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class GoogleAuthRequest {
    private String code;
    private String redirectUri;
    private String idToken;
}
