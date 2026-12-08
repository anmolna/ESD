package com.iiitb.erp.salary.dto;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Getter
@Builder
public class DisbursementBatchResponse {
    private int disbursedCount;
    private BigDecimal totalAmountDisbursed;
    private LocalDate paymentDate;
    private String description;
    private List<SalaryRecordResponse> records;
}
