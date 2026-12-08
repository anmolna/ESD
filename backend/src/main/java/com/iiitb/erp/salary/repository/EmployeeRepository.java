package com.iiitb.erp.salary.repository;

import com.iiitb.erp.salary.entity.Employee;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface EmployeeRepository extends JpaRepository<Employee, Long> {

    Optional<Employee> findByEmailIgnoreCase(String email);

    long countByDepartmentDepartmentId(Long departmentId);

    @Query("""
            SELECT e FROM Employee e
            JOIN FETCH e.department d
            ORDER BY e.employeeId ASC
            """)
    List<Employee> findAllWithDepartment();

    @Query("""
            SELECT e FROM Employee e
            JOIN FETCH e.department d
            WHERE d.departmentId = :departmentId
            ORDER BY e.employeeId ASC
            """)
    List<Employee> findByDepartmentWithDepartment(@Param("departmentId") Long departmentId);

    @Query("""
            SELECT e FROM Employee e
            JOIN FETCH e.department d
            WHERE LOWER(e.firstName) LIKE :pattern
               OR LOWER(e.lastName) LIKE :pattern
               OR LOWER(e.email) LIKE :pattern
               OR LOWER(e.title) LIKE :pattern
            ORDER BY e.employeeId ASC
            """)
    List<Employee> searchAllWithDepartment(@Param("pattern") String pattern);

    @Query("""
            SELECT e FROM Employee e
            JOIN FETCH e.department d
            WHERE d.departmentId = :departmentId
              AND (
                  LOWER(e.firstName) LIKE :pattern
                  OR LOWER(e.lastName) LIKE :pattern
                  OR LOWER(e.email) LIKE :pattern
                  OR LOWER(e.title) LIKE :pattern
              )
            ORDER BY e.employeeId ASC
            """)
    List<Employee> searchByDepartmentWithDepartment(
            @Param("departmentId") Long departmentId,
            @Param("pattern") String pattern
    );
}
