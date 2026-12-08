package com.iiitb.erp.salary.mapper;

import com.iiitb.erp.salary.dto.DepartmentResponse;
import com.iiitb.erp.salary.dto.EmployeeResponse;
import com.iiitb.erp.salary.dto.SalaryRecordResponse;
import com.iiitb.erp.salary.entity.Department;
import com.iiitb.erp.salary.entity.Employee;
import com.iiitb.erp.salary.entity.EmployeeSalary;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

@Component
public class SalaryMapper {

    public DepartmentResponse toDepartmentResponse(Department department, long employeeCount) {
        return DepartmentResponse.builder()
                .departmentId(department.getDepartmentId())
                .name(department.getName())
                .capacity(department.getCapacity())
                .employeeCount(employeeCount)
                .build();
    }

    public EmployeeResponse toEmployeeResponse(
            Employee employee,
            boolean isSelf,
            List<EmployeeSalary> salaryHistory
    ) {
        BigDecimal totalDisbursed = salaryHistory.stream()
                .map(EmployeeSalary::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        LocalDate lastPaymentDate = salaryHistory.stream()
                .map(EmployeeSalary::getPaymentDate)
                .max(Comparator.naturalOrder())
                .orElse(null);

        return EmployeeResponse.builder()
                .employeeId(employee.getEmployeeId())
                .firstName(employee.getFirstName())
                .lastName(employee.getLastName())
                .fullName(employee.getFirstName() + " " + employee.getLastName())
                .email(employee.getEmail())
                .title(employee.getTitle())
                .photographPath(employee.getPhotographPath())
                .departmentId(employee.getDepartment().getDepartmentId())
                .departmentName(employee.getDepartment().getName())
                .baseSalary(employee.getBaseSalary())
                .role(employee.getRole())
                .self(isSelf)
                .totalDisbursed(totalDisbursed)
                .disbursementCount(salaryHistory.size())
                .lastPaymentDate(lastPaymentDate)
                .build();
    }

    public SalaryRecordResponse toSalaryRecordResponse(EmployeeSalary salary) {
        Employee emp = salary.getEmployee();
        return SalaryRecordResponse.builder()
                .id(salary.getId())
                .employeeId(emp.getEmployeeId())
                .employeeName(emp.getFirstName() + " " + emp.getLastName())
                .employeeEmail(emp.getEmail())
                .employeeTitle(emp.getTitle())
                .departmentName(emp.getDepartment().getName())
                .paymentDate(salary.getPaymentDate())
                .amount(salary.getAmount())
                .description(salary.getDescription())
                .build();
    }
}
