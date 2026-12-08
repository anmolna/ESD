package com.iiitb.erp.salary.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Setter
public class SalaryRecordUpdateRequest {

    @NotNull(message = "Amount is required")
    @DecimalMin(value = "1.00", message = "Disbursement amount must be greater than 0")
    @DecimalMax(value = "10000000.00", message = "Disbursement amount cannot exceed 10,000,000.00")
    private BigDecimal amount;

    @NotNull(message = "Payment date is required")
    private LocalDate paymentDate;

    @NotBlank(message = "Description is required")
    @Size(min = 3, max = 255, message = "Description must be between 3 and 255 characters")
    private String description;
}
