package com.iiitb.erp.salary.dto;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Builder
public class SalaryRecordResponse {
    private Long id;
    private Long employeeId;
    private String employeeName;
    private String employeeEmail;
    private String employeeTitle;
    private String departmentName;
    private LocalDate paymentDate;
    private BigDecimal amount;
    private String description;
}
