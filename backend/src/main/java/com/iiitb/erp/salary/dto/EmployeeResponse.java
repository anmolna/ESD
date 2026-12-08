package com.iiitb.erp.salary.dto;

import com.iiitb.erp.salary.entity.Role;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Builder
public class EmployeeResponse {
    private Long employeeId;
    private String firstName;
    private String lastName;
    private String fullName;
    private String email;
    private String title;
    private String photographPath;
    private Long departmentId;
    private String departmentName;
    private BigDecimal baseSalary;
    private Role role;
    private boolean self;
    private BigDecimal totalDisbursed;
    private long disbursementCount;
    private LocalDate lastPaymentDate;
}
