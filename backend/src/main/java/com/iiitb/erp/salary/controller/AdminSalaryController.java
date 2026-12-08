package com.iiitb.erp.salary.controller;

import com.iiitb.erp.salary.dto.*;
import com.iiitb.erp.salary.security.EmployeePrincipal;
import com.iiitb.erp.salary.service.SalaryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminSalaryController {

    private final SalaryService salaryService;

    @GetMapping("/departments")
    public ResponseEntity<List<DepartmentResponse>> getAllDepartments(
            @AuthenticationPrincipal EmployeePrincipal principal
    ) {
        return ResponseEntity.ok(salaryService.getAllDepartments(principal.getEmployeeId()));
    }

    @GetMapping("/employees")
    public ResponseEntity<List<EmployeeResponse>> getEmployees(
            @AuthenticationPrincipal EmployeePrincipal principal,
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) String search
    ) {
        return ResponseEntity.ok(salaryService.getEmployeesForSalaryAdmin(
                principal.getEmployeeId(),
                departmentId,
                search
        ));
    }

    @PutMapping("/employees/{employeeId}/salary")
    public ResponseEntity<EmployeeResponse> updateEmployeeSalaryDetails(
            @AuthenticationPrincipal EmployeePrincipal principal,
            @PathVariable Long employeeId,
            @Valid @RequestBody SalaryUpdateRequest request
    ) {
        return ResponseEntity.ok(salaryService.updateEmployeeSalaryDetails(
                employeeId,
                request,
                principal.getEmployeeId()
        ));
    }

    @GetMapping("/salaries")
    public ResponseEntity<List<SalaryRecordResponse>> getDisbursements(
            @AuthenticationPrincipal EmployeePrincipal principal,
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) Long employeeId
    ) {
        return ResponseEntity.ok(salaryService.getAllDisbursements(
                principal.getEmployeeId(),
                departmentId,
                employeeId
        ));
    }

    @PutMapping("/salaries/{salaryId}")
    public ResponseEntity<SalaryRecordResponse> updateDisbursementRecord(
            @AuthenticationPrincipal EmployeePrincipal principal,
            @PathVariable Long salaryId,
            @Valid @RequestBody SalaryRecordUpdateRequest request
    ) {
        return ResponseEntity.ok(salaryService.updateDisbursementRecord(
                salaryId,
                request,
                principal.getEmployeeId()
        ));
    }

    @PostMapping("/salaries/disburse")
    public ResponseEntity<DisbursementBatchResponse> disburseSalaries(
            @AuthenticationPrincipal EmployeePrincipal principal,
            @Valid @RequestBody DisburseSalaryRequest request
    ) {
        DisbursementBatchResponse response = salaryService.disburseSalaries(request, principal.getEmployeeId());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
}
