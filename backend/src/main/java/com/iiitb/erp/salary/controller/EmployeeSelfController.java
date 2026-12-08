package com.iiitb.erp.salary.controller;

import com.iiitb.erp.salary.dto.EmployeeResponse;
import com.iiitb.erp.salary.dto.SalaryRecordResponse;
import com.iiitb.erp.salary.security.EmployeePrincipal;
import com.iiitb.erp.salary.service.SalaryService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/employee")
@RequiredArgsConstructor
public class EmployeeSelfController {

    private final SalaryService salaryService;

    @GetMapping("/me")
    public ResponseEntity<EmployeeResponse> getMyProfile(@AuthenticationPrincipal EmployeePrincipal principal) {
        return ResponseEntity.ok(salaryService.getMyProfile(principal.getEmployeeId()));
    }

    @GetMapping("/me/salaries")
    public ResponseEntity<List<SalaryRecordResponse>> getMySalaryHistory(@AuthenticationPrincipal EmployeePrincipal principal) {
        return ResponseEntity.ok(salaryService.getMySalaryHistory(principal.getEmployeeId()));
    }
}
