package com.iiitb.erp.salary.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
public class SalaryUpdateRequest {

    @NotNull(message = "Base salary is required")
    @DecimalMin(value = "1.00", message = "Base salary must be greater than 0")
    @DecimalMax(value = "10000000.00", message = "Base salary cannot exceed 10,000,000.00")
    private BigDecimal baseSalary;

    @Size(min = 2, max = 100, message = "Job title must be between 2 and 100 characters")
    private String title;
}
