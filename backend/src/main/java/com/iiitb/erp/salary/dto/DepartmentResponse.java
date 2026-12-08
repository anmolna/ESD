package com.iiitb.erp.salary.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class DepartmentResponse {
    private Long departmentId;
    private String name;
    private Integer capacity;
    private long employeeCount;
}
