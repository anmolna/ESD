package com.iiitb.erp.salary.security;

import com.iiitb.erp.salary.dto.GoogleAuthRequest;

public interface GoogleTokenVerifierService {

    GoogleUserInfo verify(GoogleAuthRequest request);

    record GoogleUserInfo(String email, String name, String pictureUrl) {}
}
