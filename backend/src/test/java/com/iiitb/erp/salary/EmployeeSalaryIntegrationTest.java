package com.iiitb.erp.salary;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.iiitb.erp.salary.dto.DisburseSalaryRequest;
import com.iiitb.erp.salary.dto.GoogleAuthRequest;
import com.iiitb.erp.salary.dto.SalaryRecordUpdateRequest;
import com.iiitb.erp.salary.dto.SalaryUpdateRequest;
import com.iiitb.erp.salary.entity.Employee;
import com.iiitb.erp.salary.exception.InvalidOAuthTokenException;
import com.iiitb.erp.salary.repository.EmployeeRepository;
import com.iiitb.erp.salary.repository.EmployeeSalaryRepository;
import com.iiitb.erp.salary.security.GoogleTokenVerifierService;
import com.iiitb.erp.salary.security.GoogleTokenVerifierService.GoogleUserInfo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class EmployeeSalaryIntegrationTest {

    @TestConfiguration
    static class StubOAuthConfig {
        @Bean
        @Primary
        StubGoogleTokenVerifierService stubGoogleTokenVerifierService() {
            return new StubGoogleTokenVerifierService();
        }
    }

    static class StubGoogleTokenVerifierService implements GoogleTokenVerifierService {
        private final AtomicReference<GoogleUserInfo> nextUser = new AtomicReference<>();
        private final AtomicReference<RuntimeException> nextError = new AtomicReference<>();

        void expectUser(String email, String name) {
            nextError.set(null);
            nextUser.set(new GoogleUserInfo(email, name, "https://example.com/pic.png"));
        }

        void expectError(RuntimeException ex) {
            nextUser.set(null);
            nextError.set(ex);
        }

        @Override
        public GoogleUserInfo verify(GoogleAuthRequest request) {
            RuntimeException err = nextError.get();
            if (err != null) {
                throw err;
            }
            return nextUser.get();
        }
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private EmployeeRepository employeeRepository;

    @Autowired
    private EmployeeSalaryRepository employeeSalaryRepository;

    @Autowired
    private StubGoogleTokenVerifierService stubVerifier;

    private String adminJwt;
    private String userJwt;
    private Employee adminEmployee;
    private Employee normalUserEmployee;

    @BeforeEach
    void setUp() throws Exception {
        adminEmployee = employeeRepository.findByEmailIgnoreCase("accounts.admin@iiitb.ac.in").orElseThrow();
        normalUserEmployee = employeeRepository.findByEmailIgnoreCase("faculty.user@iiitb.ac.in").orElseThrow();

        adminJwt = loginAs("accounts.admin@iiitb.ac.in", "Anmol Nayyar");
        userJwt = loginAs("faculty.user@iiitb.ac.in", "Rohan Verma");
    }

    private String loginAs(String email, String name) throws Exception {
        stubVerifier.expectUser(email, name);

        GoogleAuthRequest authRequest = new GoogleAuthRequest();
        authRequest.setIdToken("mock-google-id-token-for-" + email);

        MvcResult result = mockMvc.perform(post("/api/auth/google")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(authRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn();

        return objectMapper.readTree(result.getResponse().getContentAsString()).get("token").asText();
    }

    @Test
    void rbac_unauthenticatedRequestReturns401Json() throws Exception {
        mockMvc.perform(get("/api/admin/employees"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message").isNotEmpty());
    }

    @Test
    void auth_invalidGoogleTokenReturns401() throws Exception {
        stubVerifier.expectError(new InvalidOAuthTokenException("Invalid or expired Google ID token."));

        GoogleAuthRequest request = new GoogleAuthRequest();
        request.setIdToken("bad-token");

        mockMvc.perform(post("/api/auth/google")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message").value("Invalid or expired Google ID token."));
    }

    @Test
    void auth_unregisteredGoogleEmailReturns403() throws Exception {
        stubVerifier.expectUser("stranger@gmail.com", "Stranger");

        GoogleAuthRequest request = new GoogleAuthRequest();
        request.setIdToken("valid-token-unknown-email");

        mockMvc.perform(post("/api/auth/google")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void rbac_normalUserCanViewOwnProfileAndSalariesButCannotAccessAdminEndpoints() throws Exception {
        mockMvc.perform(get("/api/employee/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("faculty.user@iiitb.ac.in"))
                .andExpect(jsonPath("$.role").value("USER"));

        mockMvc.perform(get("/api/employee/me/salaries")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());

        // Admin endpoints must strictly deny Normal User with 403 Forbidden
        mockMvc.perform(get("/api/admin/employees")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userJwt))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        DisburseSalaryRequest disburseRequest = new DisburseSalaryRequest();
        disburseRequest.setEmployeeIds(List.of(4L));
        disburseRequest.setPaymentDate(LocalDate.of(2026, 12, 1));
        disburseRequest.setDescription("Unauthorized Attempt");

        mockMvc.perform(post("/api/admin/salaries/disburse")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(disburseRequest)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void normalFlow_accountsAdminUpdatesSalaryAndDisbursesSingleAndBatch() throws Exception {
        // 1. Modify another employee's salary details
        SalaryUpdateRequest updateRequest = new SalaryUpdateRequest();
        updateRequest.setBaseSalary(new BigDecimal("118500.00"));
        updateRequest.setTitle("Senior Assistant Professor");

        mockMvc.perform(put("/api/admin/employees/{id}/salary", 4L)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.baseSalary").value(118500.00))
                .andExpect(jsonPath("$.title").value("Senior Assistant Professor"));

        // 2. Single employee disbursement with custom override amount
        DisburseSalaryRequest singleDisburse = new DisburseSalaryRequest();
        singleDisburse.setEmployeeIds(List.of(normalUserEmployee.getEmployeeId()));
        singleDisburse.setPaymentDate(LocalDate.of(2026, 12, 5));
        singleDisburse.setDescription("December 2026 Payroll");
        singleDisburse.setOverrideAmount(new BigDecimal("140000.00"));

        mockMvc.perform(post("/api/admin/salaries/disburse")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(singleDisburse)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.disbursedCount").value(1))
                .andExpect(jsonPath("$.totalAmountDisbursed").value(140000.00));

        // 3. Batch disbursement to multiple other employees (excluding logged-in admin)
        DisburseSalaryRequest batchDisburse = new DisburseSalaryRequest();
        batchDisburse.setEmployeeIds(List.of(3L, 4L, 5L));
        batchDisburse.setPaymentDate(LocalDate.of(2026, 12, 5));
        batchDisburse.setDescription("December 2026 Payroll Batch");

        mockMvc.perform(post("/api/admin/salaries/disburse")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(batchDisburse)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.disbursedCount").value(3))
                .andExpect(jsonPath("$.totalAmountDisbursed").value(278500.00));

        // 4. Modify an existing disbursement record for another employee
        SalaryRecordUpdateRequest recordUpdate = new SalaryRecordUpdateRequest();
        recordUpdate.setAmount(new BigDecimal("136000.00"));
        recordUpdate.setPaymentDate(LocalDate.of(2026, 10, 31));
        recordUpdate.setDescription("Monthly Salary - October 2026 (Revised)");

        mockMvc.perform(put("/api/admin/salaries/{salaryId}", 2L)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(recordUpdate)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.amount").value(136000.00))
                .andExpect(jsonPath("$.description").value("Monthly Salary - October 2026 (Revised)"));
    }

    @Test
    void exceptionFlow_selfDisbursementBlockedAndRollsBackBatchAtomically() throws Exception {
        long countBefore = employeeSalaryRepository.count();

        DisburseSalaryRequest selfBatch = new DisburseSalaryRequest();
        selfBatch.setEmployeeIds(List.of(6L, adminEmployee.getEmployeeId()));
        selfBatch.setPaymentDate(LocalDate.of(2026, 12, 6));
        selfBatch.setDescription("Attempted Self Disbursement");

        mockMvc.perform(post("/api/admin/salaries/disburse")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(selfBatch)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value(containsString("Self-disbursement")));

        assertThat(employeeSalaryRepository.count()).isEqualTo(countBefore);
    }

    @Test
    void exceptionFlow_selfSalaryModificationBlockedWith403() throws Exception {
        SalaryUpdateRequest selfUpdate = new SalaryUpdateRequest();
        selfUpdate.setBaseSalary(new BigDecimal("999999.00"));

        mockMvc.perform(put("/api/admin/employees/{id}/salary", adminEmployee.getEmployeeId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(selfUpdate)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        // Self-disbursement record edit (record ID 1 belongs to employee 1) -> 403
        SalaryRecordUpdateRequest selfRecordEdit = new SalaryRecordUpdateRequest();
        selfRecordEdit.setAmount(new BigDecimal("250000.00"));
        selfRecordEdit.setPaymentDate(LocalDate.of(2026, 10, 31));
        selfRecordEdit.setDescription("Self Edit Attempt");

        mockMvc.perform(put("/api/admin/salaries/{salaryId}", 1L)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(selfRecordEdit)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void exceptionFlow_duplicateMonthlyDisbursementReturns409UnlessBonusEnabled() throws Exception {
        DisburseSalaryRequest first = new DisburseSalaryRequest();
        first.setEmployeeIds(List.of(7L));
        first.setPaymentDate(LocalDate.of(2026, 9, 30));
        first.setDescription("September 2026 Payroll");

        mockMvc.perform(post("/api/admin/salaries/disburse")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(first)))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/admin/salaries/disburse")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(first)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        first.setAllowAdditionalInSameMonth(true);
        first.setDescription("September 2026 Performance Bonus");
        first.setOverrideAmount(new BigDecimal("15000.00"));

        mockMvc.perform(post("/api/admin/salaries/disburse")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(first)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.totalAmountDisbursed").value(15000.00));
    }

    @Test
    void exceptionFlow_validationErrorsAndMissingIdsNeverReturn500() throws Exception {
        SalaryUpdateRequest negativeSalary = new SalaryUpdateRequest();
        negativeSalary.setBaseSalary(new BigDecimal("-500.00"));

        mockMvc.perform(put("/api/admin/employees/{id}/salary", 4L)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(negativeSalary)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors.baseSalary").isNotEmpty());

        mockMvc.perform(put("/api/admin/employees/not-a-number/salary")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"baseSalary\": 50000}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        SalaryUpdateRequest validUpdate = new SalaryUpdateRequest();
        validUpdate.setBaseSalary(new BigDecimal("50000.00"));

        mockMvc.perform(put("/api/admin/employees/{id}/salary", 9999L)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validUpdate)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));

        mockMvc.perform(post("/api/admin/salaries/disburse")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{invalid-json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void exceptionFlow_batchEdgeCasesRollBackCleanlyWithout500() throws Exception {
        long countBefore = employeeSalaryRepository.count();

        // 1. Override amount on multi-employee batch -> 400
        DisburseSalaryRequest multiOverride = new DisburseSalaryRequest();
        multiOverride.setEmployeeIds(List.of(5L, 6L));
        multiOverride.setPaymentDate(LocalDate.of(2026, 8, 31));
        multiOverride.setDescription("August 2026 Payroll");
        multiOverride.setOverrideAmount(new BigDecimal("50000.00"));

        mockMvc.perform(post("/api/admin/salaries/disburse")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(multiOverride)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        // 2. Duplicate employee IDs in batch -> 400
        DisburseSalaryRequest duplicateIds = new DisburseSalaryRequest();
        duplicateIds.setEmployeeIds(List.of(5L, 5L));
        duplicateIds.setPaymentDate(LocalDate.of(2026, 8, 31));
        duplicateIds.setDescription("August 2026 Payroll");

        mockMvc.perform(post("/api/admin/salaries/disburse")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(duplicateIds)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        // 3. Batch containing non-existent employee ID -> 404 + atomic rollback
        DisburseSalaryRequest missingMember = new DisburseSalaryRequest();
        missingMember.setEmployeeIds(List.of(5L, 9999L));
        missingMember.setPaymentDate(LocalDate.of(2026, 8, 31));
        missingMember.setDescription("August 2026 Payroll");

        mockMvc.perform(post("/api/admin/salaries/disburse")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(missingMember)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));

        // 4. Far-future payment date (> 31 days ahead) -> 400
        DisburseSalaryRequest futureDate = new DisburseSalaryRequest();
        futureDate.setEmployeeIds(List.of(5L));
        futureDate.setPaymentDate(LocalDate.now().plusMonths(6));
        futureDate.setDescription("Future Payroll");

        mockMvc.perform(post("/api/admin/salaries/disburse")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(futureDate)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        assertThat(employeeSalaryRepository.count()).isEqualTo(countBefore);
    }

    @Test
    void adminFilters_departmentAndSearchQueriesWorkWithPostgreSqlMode() throws Exception {
        // 1. All employees (no filters)
        mockMvc.perform(get("/api/admin/employees")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(7));

        // 2. Department filter only (Accounts = 1 -> 2 employees)
        mockMvc.perform(get("/api/admin/employees")
                        .param("departmentId", "1")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        // 3. Search filter only ("rohan" -> 1 employee)
        mockMvc.perform(get("/api/admin/employees")
                        .param("search", "rohan")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].firstName").value("Rohan"));

        // 4. Both departmentId and search filter ("meera" in Accounts = 1)
        mockMvc.perform(get("/api/admin/employees")
                        .param("departmentId", "1")
                        .param("search", "meera")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].firstName").value("Meera"));

        // 5. Salary ledger all vs departmentId filter
        mockMvc.perform(get("/api/admin/salaries")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());

        mockMvc.perform(get("/api/admin/salaries")
                        .param("departmentId", "1")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }
}
