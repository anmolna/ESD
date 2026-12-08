package com.iiitb.erp.salary.service;

import com.iiitb.erp.salary.dto.*;
import com.iiitb.erp.salary.entity.Department;
import com.iiitb.erp.salary.entity.Employee;
import com.iiitb.erp.salary.entity.EmployeeSalary;
import com.iiitb.erp.salary.entity.Role;
import com.iiitb.erp.salary.exception.*;
import com.iiitb.erp.salary.mapper.SalaryMapper;
import com.iiitb.erp.salary.repository.DepartmentRepository;
import com.iiitb.erp.salary.repository.EmployeeRepository;
import com.iiitb.erp.salary.repository.EmployeeSalaryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SalaryService {

    private final DepartmentRepository departmentRepository;
    private final EmployeeRepository employeeRepository;
    private final EmployeeSalaryRepository employeeSalaryRepository;
    private final SalaryMapper salaryMapper;

    @Transactional(readOnly = true)
    public EmployeeResponse getMyProfile(Long currentEmployeeId) {
        Employee employee = findEmployeeOrThrow(currentEmployeeId);
        List<EmployeeSalary> history = employeeSalaryRepository.findByEmployeeIdOrdered(currentEmployeeId);
        return salaryMapper.toEmployeeResponse(employee, true, history);
    }

    @Transactional(readOnly = true)
    public List<SalaryRecordResponse> getMySalaryHistory(Long currentEmployeeId) {
        findEmployeeOrThrow(currentEmployeeId);
        return employeeSalaryRepository.findByEmployeeIdOrdered(currentEmployeeId).stream()
                .map(salaryMapper::toSalaryRecordResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<DepartmentResponse> getAllDepartments(Long currentEmployeeId) {
        requireAccountsAdmin(currentEmployeeId);
        return departmentRepository.findAll().stream()
                .sorted(Comparator.comparing(Department::getName))
                .map(dept -> salaryMapper.toDepartmentResponse(
                        dept,
                        employeeRepository.countByDepartmentDepartmentId(dept.getDepartmentId())
                ))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<EmployeeResponse> getEmployeesForSalaryAdmin(
            Long currentEmployeeId,
            Long departmentId,
            String search
    ) {
        requireAccountsAdmin(currentEmployeeId);
        String trimmedSearch = (search != null && !search.isBlank()) ? search.trim() : null;
        List<Employee> employees = findEmployeesByFilters(departmentId, trimmedSearch);

        Map<Long, List<EmployeeSalary>> salaryByEmployee = findSalariesByDepartment(departmentId)
                .stream()
                .collect(Collectors.groupingBy(es -> es.getEmployee().getEmployeeId()));

        return employees.stream()
                .map(emp -> salaryMapper.toEmployeeResponse(
                        emp,
                        emp.getEmployeeId().equals(currentEmployeeId),
                        salaryByEmployee.getOrDefault(emp.getEmployeeId(), List.of())
                ))
                .toList();
    }

    @Transactional
    public EmployeeResponse updateEmployeeSalaryDetails(
            Long targetEmployeeId,
            SalaryUpdateRequest request,
            Long currentEmployeeId
    ) {
        requireAccountsAdmin(currentEmployeeId);

        if (targetEmployeeId.equals(currentEmployeeId)) {
            throw new SelfSalaryModificationException(
                    "Self-modification prohibited: the logged-in Accounts employee cannot modify their own salary details."
            );
        }

        Employee target = findEmployeeOrThrow(targetEmployeeId);
        target.setBaseSalary(request.getBaseSalary());
        if (request.getTitle() != null) {
            String trimmedTitle = request.getTitle().trim();
            if (trimmedTitle.length() < 2) {
                throw new BusinessValidationException("Job title must be at least 2 characters when provided.");
            }
            target.setTitle(trimmedTitle);
        }

        Employee saved = employeeRepository.save(target);
        List<EmployeeSalary> history = employeeSalaryRepository.findByEmployeeIdOrdered(saved.getEmployeeId());
        return salaryMapper.toEmployeeResponse(saved, false, history);
    }

    @Transactional(readOnly = true)
    public List<SalaryRecordResponse> getAllDisbursements(Long currentEmployeeId, Long departmentId, Long employeeId) {
        requireAccountsAdmin(currentEmployeeId);
        if (employeeId != null) {
            findEmployeeOrThrow(employeeId);
            return employeeSalaryRepository.findByEmployeeIdOrdered(employeeId).stream()
                    .map(salaryMapper::toSalaryRecordResponse)
                    .toList();
        }
        return findSalariesByDepartment(departmentId).stream()
                .map(salaryMapper::toSalaryRecordResponse)
                .toList();
    }

    private List<Employee> findEmployeesByFilters(Long departmentId, String trimmedSearch) {
        if (departmentId == null && trimmedSearch == null) {
            return employeeRepository.findAllWithDepartment();
        }
        if (departmentId != null && trimmedSearch == null) {
            return employeeRepository.findByDepartmentWithDepartment(departmentId);
        }
        String pattern = "%" + trimmedSearch.toLowerCase(Locale.ROOT) + "%";
        if (departmentId == null) {
            return employeeRepository.searchAllWithDepartment(pattern);
        }
        return employeeRepository.searchByDepartmentWithDepartment(departmentId, pattern);
    }

    private List<EmployeeSalary> findSalariesByDepartment(Long departmentId) {
        return (departmentId == null)
                ? employeeSalaryRepository.findAllWithEmployeeAndDepartment()
                : employeeSalaryRepository.findByDepartmentWithEmployeeAndDepartment(departmentId);
    }

    @Transactional
    public SalaryRecordResponse updateDisbursementRecord(
            Long salaryId,
            SalaryRecordUpdateRequest request,
            Long currentEmployeeId
    ) {
        requireAccountsAdmin(currentEmployeeId);
        validatePaymentDate(request.getPaymentDate());

        EmployeeSalary record = employeeSalaryRepository.findByIdWithEmployee(salaryId)
                .orElseThrow(() -> new ResourceNotFoundException("Salary disbursement record with ID " + salaryId + " not found."));

        if (record.getEmployee().getEmployeeId().equals(currentEmployeeId)) {
            throw new SelfSalaryModificationException(
                    "Self-modification prohibited: you cannot alter salary disbursement records belonging to yourself."
            );
        }

        record.setAmount(request.getAmount());
        record.setPaymentDate(request.getPaymentDate());
        record.setDescription(request.getDescription().trim());

        EmployeeSalary saved = employeeSalaryRepository.save(record);
        return salaryMapper.toSalaryRecordResponse(saved);
    }

    @Transactional
    public DisbursementBatchResponse disburseSalaries(DisburseSalaryRequest request, Long currentEmployeeId) {
        requireAccountsAdmin(currentEmployeeId);
        validatePaymentDate(request.getPaymentDate());

        List<Long> requestedIds = request.getEmployeeIds();
        Set<Long> uniqueIds = new LinkedHashSet<>(requestedIds);
        if (uniqueIds.size() != requestedIds.size()) {
            throw new BusinessValidationException("Duplicate employee IDs detected in disbursement selection.");
        }

        if (uniqueIds.contains(currentEmployeeId)) {
            throw new SelfDisbursementException(
                    "Self-disbursement is not allowed: logged-in Accounts employee (ID "
                            + currentEmployeeId + ") cannot disburse salary to themselves."
            );
        }

        if (request.getOverrideAmount() != null && uniqueIds.size() > 1) {
            throw new BusinessValidationException(
                    "Custom override amount can only be used when disbursing salary for a single employee."
            );
        }

        Map<Long, Employee> employeeMap = employeeRepository.findAllById(uniqueIds).stream()
                .collect(Collectors.toMap(Employee::getEmployeeId, emp -> emp));

        List<Long> missingIds = uniqueIds.stream()
                .filter(id -> !employeeMap.containsKey(id))
                .toList();
        if (!missingIds.isEmpty()) {
            throw new ResourceNotFoundException("Employee(s) not found for ID(s): " + missingIds);
        }

        LocalDate paymentDate = request.getPaymentDate();
        YearMonth targetMonth = YearMonth.from(paymentDate);
        LocalDate monthStart = targetMonth.atDay(1);
        LocalDate monthEnd = targetMonth.atEndOfMonth();

        if (!request.isAllowAdditionalInSameMonth()) {
            List<String> alreadyPaidNames = new ArrayList<>();
            for (Long empId : uniqueIds) {
                if (employeeSalaryRepository.existsForEmployeeInDateRange(empId, monthStart, monthEnd)) {
                    Employee emp = employeeMap.get(empId);
                    alreadyPaidNames.add(emp.getFirstName() + " " + emp.getLastName() + " (ID " + empId + ")");
                }
            }
            if (!alreadyPaidNames.isEmpty()) {
                throw new DuplicateDisbursementException(
                        "Salary has already been disbursed for " + targetMonth + " to: "
                                + String.join(", ", alreadyPaidNames)
                                + ". Enable 'Bonus / Additional Disbursement' to issue another payment in the same month."
                );
            }
        }

        String cleanDescription = request.getDescription().trim();
        List<EmployeeSalary> toSave = new ArrayList<>();
        BigDecimal totalAmount = BigDecimal.ZERO;

        for (Long empId : uniqueIds) {
            Employee target = employeeMap.get(empId);
            BigDecimal amount = (request.getOverrideAmount() != null)
                    ? request.getOverrideAmount()
                    : target.getBaseSalary();

            if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
                throw new BusinessValidationException(
                        "Salary amount must be greater than 0 for employee " + target.getFirstName() + " " + target.getLastName()
                );
            }

            toSave.add(EmployeeSalary.builder()
                    .employee(target)
                    .paymentDate(paymentDate)
                    .amount(amount)
                    .description(cleanDescription)
                    .build());
            totalAmount = totalAmount.add(amount);
        }

        List<EmployeeSalary> savedRecords = employeeSalaryRepository.saveAll(toSave);
        List<SalaryRecordResponse> responseRecords = savedRecords.stream()
                .map(salaryMapper::toSalaryRecordResponse)
                .toList();

        return DisbursementBatchResponse.builder()
                .disbursedCount(responseRecords.size())
                .totalAmountDisbursed(totalAmount)
                .paymentDate(paymentDate)
                .description(cleanDescription)
                .records(responseRecords)
                .build();
    }

    private Employee requireAccountsAdmin(Long currentEmployeeId) {
        Employee current = findEmployeeOrThrow(currentEmployeeId);
        if (current.getRole() != Role.ADMIN || !current.isAccountsDepartment()) {
            throw new UnauthorizedRoleException(
                    "Access denied: Only employees of the Accounts department with ADMIN role can manage or disburse salaries."
            );
        }
        return current;
    }

    private Employee findEmployeeOrThrow(Long employeeId) {
        return employeeRepository.findById(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException("Employee with ID " + employeeId + " not found."));
    }

    private void validatePaymentDate(LocalDate paymentDate) {
        if (paymentDate == null) {
            throw new BusinessValidationException("Payment date is required.");
        }
        LocalDate earliestAllowed = LocalDate.of(2000, 1, 1);
        LocalDate latestAllowed = LocalDate.now().plusDays(31);
        if (paymentDate.isBefore(earliestAllowed) || paymentDate.isAfter(latestAllowed)) {
            throw new BusinessValidationException(
                    "Payment date must be between " + earliestAllowed + " and " + latestAllowed + "."
            );
        }
    }
}
