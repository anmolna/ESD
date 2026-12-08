package com.iiitb.erp.salary.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Getter
@Setter
public class DisburseSalaryRequest {

    @NotEmpty(message = "Select at least one employee for salary disbursement")
    private List<@NotNull(message = "Employee ID cannot be null") Long> employeeIds;

    @NotNull(message = "Payment date is required")
    private LocalDate paymentDate;

    @NotBlank(message = "Disbursement description is required")
    @Size(min = 3, max = 255, message = "Description must be between 3 and 255 characters")
    private String description;

    @DecimalMin(value = "1.00", message = "Override amount must be greater than 0")
    @DecimalMax(value = "10000000.00", message = "Override amount cannot exceed 10,000,000.00")
    private BigDecimal overrideAmount;

    private boolean allowAdditionalInSameMonth = false;
}
