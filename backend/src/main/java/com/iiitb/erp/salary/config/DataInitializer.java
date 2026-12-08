package com.iiitb.erp.salary.config;

import com.iiitb.erp.salary.entity.Department;
import com.iiitb.erp.salary.entity.Employee;
import com.iiitb.erp.salary.entity.EmployeeSalary;
import com.iiitb.erp.salary.entity.Role;
import com.iiitb.erp.salary.repository.DepartmentRepository;
import com.iiitb.erp.salary.repository.EmployeeRepository;
import com.iiitb.erp.salary.repository.EmployeeSalaryRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Seeds baseline Academic ERP HR & Salary data on startup when tables are empty,
 * and ensures configured APP_ADMIN_EMAIL and APP_USER_EMAIL accounts exist with distinct roles.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final DepartmentRepository departmentRepository;
    private final EmployeeRepository employeeRepository;
    private final EmployeeSalaryRepository employeeSalaryRepository;
    private final AppProperties appProperties;

    @Override
    @Transactional
    public void run(String... args) {
        if (!appProperties.getSeed().isEnabled()) {
            return;
        }

        String adminEmail = normalizeEmail(appProperties.getSeed().getAdminEmail(), "accounts.admin@iiitb.ac.in");
        String userEmail = normalizeEmail(appProperties.getSeed().getUserEmail(), "faculty.user@iiitb.ac.in");

        if (adminEmail.equalsIgnoreCase(userEmail)) {
            log.warn("APP_ADMIN_EMAIL and APP_USER_EMAIL must be separate email accounts; using distinct fallback for Normal User.");
            userEmail = "faculty.user@iiitb.ac.in";
        }

        if (departmentRepository.count() == 0 && employeeRepository.count() == 0) {
            seedInitialData(adminEmail, userEmail);
        } else {
            syncConfiguredEmails(adminEmail, userEmail);
        }
    }

    private void seedInitialData(String adminEmail, String userEmail) {
        Department accounts = departmentRepository.save(Department.builder().name("Accounts").capacity(15).build());
        Department cs = departmentRepository.save(Department.builder().name("Computer Science").capacity(40).build());
        Department hr = departmentRepository.save(Department.builder().name("Human Resources").capacity(12).build());
        Department adminDept = departmentRepository.save(Department.builder().name("Admin").capacity(20).build());
        Department outreach = departmentRepository.save(Department.builder().name("Outreach").capacity(10).build());

        Employee e1 = employeeRepository.save(Employee.builder()
                .firstName("Anmol").lastName("Nayyar").email(adminEmail)
                .title("Senior Accounts Officer").photographPath("/avatars/emp-1.svg")
                .department(accounts).baseSalary(new BigDecimal("95000.00")).role(Role.ADMIN).build());

        Employee e2 = employeeRepository.save(Employee.builder()
                .firstName("Rohan").lastName("Verma").email(userEmail)
                .title("Associate Professor").photographPath("/avatars/emp-2.svg")
                .department(cs).baseSalary(new BigDecimal("135000.00")).role(Role.USER).build());

        Employee e3 = employeeRepository.save(Employee.builder()
                .firstName("Meera").lastName("Nair").email("meera.nair@iiitb.ac.in")
                .title("Accounts Executive").photographPath("/avatars/emp-3.svg")
                .department(accounts).baseSalary(new BigDecimal("72000.00")).role(Role.ADMIN).build());

        Employee e4 = employeeRepository.save(Employee.builder()
                .firstName("Vikram").lastName("Patel").email("vikram.patel@iiitb.ac.in")
                .title("Assistant Professor").photographPath("/avatars/emp-4.svg")
                .department(cs).baseSalary(new BigDecimal("112000.00")).role(Role.USER).build());

        Employee e5 = employeeRepository.save(Employee.builder()
                .firstName("Kavita").lastName("Rao").email("kavita.rao@iiitb.ac.in")
                .title("HR Manager").photographPath("/avatars/emp-5.svg")
                .department(hr).baseSalary(new BigDecimal("88000.00")).role(Role.USER).build());

        Employee e6 = employeeRepository.save(Employee.builder()
                .firstName("Arjun").lastName("Desai").email("arjun.desai@iiitb.ac.in")
                .title("System Administrator").photographPath("/avatars/emp-6.svg")
                .department(adminDept).baseSalary(new BigDecimal("82000.00")).role(Role.USER).build());

        employeeRepository.save(Employee.builder()
                .firstName("Priya").lastName("Menon").email("priya.menon@iiitb.ac.in")
                .title("Placement Coordinator").photographPath("/avatars/emp-7.svg")
                .department(outreach).baseSalary(new BigDecimal("76000.00")).role(Role.USER).build());

        employeeSalaryRepository.saveAll(List.of(
                EmployeeSalary.builder().employee(e1).paymentDate(LocalDate.of(2026, 10, 31)).amount(new BigDecimal("95000.00")).description("Monthly Salary - October 2026").build(),
                EmployeeSalary.builder().employee(e2).paymentDate(LocalDate.of(2026, 10, 31)).amount(new BigDecimal("135000.00")).description("Monthly Salary - October 2026").build(),
                EmployeeSalary.builder().employee(e3).paymentDate(LocalDate.of(2026, 10, 31)).amount(new BigDecimal("72000.00")).description("Monthly Salary - October 2026").build(),
                EmployeeSalary.builder().employee(e4).paymentDate(LocalDate.of(2026, 10, 31)).amount(new BigDecimal("112000.00")).description("Monthly Salary - October 2026").build(),
                EmployeeSalary.builder().employee(e5).paymentDate(LocalDate.of(2026, 10, 31)).amount(new BigDecimal("88000.00")).description("Monthly Salary - October 2026").build(),
                EmployeeSalary.builder().employee(e2).paymentDate(LocalDate.of(2026, 11, 30)).amount(new BigDecimal("135000.00")).description("Monthly Salary - November 2026").build(),
                EmployeeSalary.builder().employee(e3).paymentDate(LocalDate.of(2026, 11, 30)).amount(new BigDecimal("72000.00")).description("Monthly Salary - November 2026").build(),
                EmployeeSalary.builder().employee(e4).paymentDate(LocalDate.of(2026, 11, 30)).amount(new BigDecimal("112000.00")).description("Monthly Salary - November 2026").build(),
                EmployeeSalary.builder().employee(e6).paymentDate(LocalDate.of(2026, 11, 30)).amount(new BigDecimal("82000.00")).description("Monthly Salary - November 2026").build()
        ));

        log.info("Seeded Academic ERP Use Case 4.4 data. Admin email: {}, Normal User email: {}", adminEmail, userEmail);
    }

    private void syncConfiguredEmails(String adminEmail, String userEmail) {
        if (employeeRepository.findByEmailIgnoreCase(adminEmail).isEmpty()) {
            employeeRepository.findById(1L).ifPresent(emp -> {
                if (emp.isAccountsDepartment()) {
                    emp.setEmail(adminEmail);
                    emp.setRole(Role.ADMIN);
                    employeeRepository.save(emp);
                    log.info("Synced Accounts Admin email to {}", adminEmail);
                }
            });
        }
        if (employeeRepository.findByEmailIgnoreCase(userEmail).isEmpty()) {
            employeeRepository.findById(2L).ifPresent(emp -> {
                if (!emp.isAccountsDepartment()) {
                    emp.setEmail(userEmail);
                    emp.setRole(Role.USER);
                    employeeRepository.save(emp);
                    log.info("Synced Normal User email to {}", userEmail);
                }
            });
        }
    }

    private String normalizeEmail(String configured, String fallback) {
        if (configured == null || configured.isBlank()) {
            return fallback;
        }
        return configured.trim().toLowerCase();
    }
}
