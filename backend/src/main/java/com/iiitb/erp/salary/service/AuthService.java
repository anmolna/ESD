package com.iiitb.erp.salary.service;

import com.iiitb.erp.salary.config.AppProperties;
import com.iiitb.erp.salary.dto.AuthConfigResponse;
import com.iiitb.erp.salary.dto.AuthResponse;
import com.iiitb.erp.salary.dto.GoogleAuthRequest;
import com.iiitb.erp.salary.entity.Employee;
import com.iiitb.erp.salary.entity.EmployeeSalary;
import com.iiitb.erp.salary.exception.UnregisteredUserException;
import com.iiitb.erp.salary.mapper.SalaryMapper;
import com.iiitb.erp.salary.repository.EmployeeRepository;
import com.iiitb.erp.salary.repository.EmployeeSalaryRepository;
import com.iiitb.erp.salary.security.GoogleTokenVerifierService;
import com.iiitb.erp.salary.security.GoogleTokenVerifierService.GoogleUserInfo;
import com.iiitb.erp.salary.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final AppProperties appProperties;
    private final GoogleTokenVerifierService googleTokenVerifierService;
    private final EmployeeRepository employeeRepository;
    private final EmployeeSalaryRepository employeeSalaryRepository;
    private final JwtService jwtService;
    private final SalaryMapper salaryMapper;

    public AuthConfigResponse getOAuthConfig() {
        String clientId = appProperties.getGoogle().getClientId();
        String clientSecret = appProperties.getGoogle().getClientSecret();
        boolean hasClientId = clientId != null && !clientId.isBlank();
        boolean hasSecret = clientSecret != null && !clientSecret.isBlank();

        return AuthConfigResponse.builder()
                .googleClientId(hasClientId ? clientId.trim() : "")
                .redirectUri(appProperties.getGoogle().getRedirectUri())
                .oauthMode(hasSecret ? "authorization_code" : "id_token")
                .configured(hasClientId)
                .adminDepartmentName("Accounts")
                .build();
    }

    @Transactional(readOnly = true)
    public AuthResponse authenticateWithGoogle(GoogleAuthRequest request) {
        GoogleUserInfo userInfo = googleTokenVerifierService.verify(request);

        Employee employee = employeeRepository.findByEmailIgnoreCase(userInfo.email())
                .orElseThrow(() -> new UnregisteredUserException(
                        "No Academic ERP employee record is registered for email '" + userInfo.email()
                                + "'. Please sign in with a registered university employee Google account."
                ));

        List<EmployeeSalary> history = employeeSalaryRepository.findByEmployeeIdOrdered(employee.getEmployeeId());
        String jwt = jwtService.generateToken(employee);

        return AuthResponse.builder()
                .token(jwt)
                .tokenType("Bearer")
                .expiresInMs(jwtService.getExpirationMs())
                .employee(salaryMapper.toEmployeeResponse(employee, true, history))
                .googlePictureUrl(userInfo.pictureUrl())
                .build();
    }
}
