package com.iiitb.erp.salary.repository;

import com.iiitb.erp.salary.entity.EmployeeSalary;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface EmployeeSalaryRepository extends JpaRepository<EmployeeSalary, Long> {

    @Query("""
            SELECT es FROM EmployeeSalary es
            JOIN FETCH es.employee e
            JOIN FETCH e.department d
            WHERE e.employeeId = :employeeId
            ORDER BY es.paymentDate DESC, es.id DESC
            """)
    List<EmployeeSalary> findByEmployeeIdOrdered(@Param("employeeId") Long employeeId);

    @Query("""
            SELECT es FROM EmployeeSalary es
            JOIN FETCH es.employee e
            JOIN FETCH e.department d
            ORDER BY es.paymentDate DESC, es.id DESC
            """)
    List<EmployeeSalary> findAllWithEmployeeAndDepartment();

    @Query("""
            SELECT es FROM EmployeeSalary es
            JOIN FETCH es.employee e
            JOIN FETCH e.department d
            WHERE d.departmentId = :departmentId
            ORDER BY es.paymentDate DESC, es.id DESC
            """)
    List<EmployeeSalary> findByDepartmentWithEmployeeAndDepartment(@Param("departmentId") Long departmentId);

    @Query("""
            SELECT es FROM EmployeeSalary es
            JOIN FETCH es.employee e
            JOIN FETCH e.department d
            WHERE es.id = :id
            """)
    Optional<EmployeeSalary> findByIdWithEmployee(@Param("id") Long id);

    @Query("""
            SELECT COUNT(es) > 0 FROM EmployeeSalary es
            WHERE es.employee.employeeId = :employeeId
              AND es.paymentDate >= :monthStart
              AND es.paymentDate <= :monthEnd
            """)
    boolean existsForEmployeeInDateRange(
            @Param("employeeId") Long employeeId,
            @Param("monthStart") LocalDate monthStart,
            @Param("monthEnd") LocalDate monthEnd
    );
}
