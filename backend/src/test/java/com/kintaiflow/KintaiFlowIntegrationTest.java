package com.kintaiflow;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.kintaiflow.entity.Department;
import com.kintaiflow.entity.User;
import com.kintaiflow.entity.WorkShift;
import com.kintaiflow.entity.enums.Role;
import com.kintaiflow.repository.DepartmentRepository;
import com.kintaiflow.repository.UserRepository;
import com.kintaiflow.repository.WorkShiftRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class KintaiFlowIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private DepartmentRepository departmentRepository;
    @Autowired private WorkShiftRepository workShiftRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    private String devToken;

    @BeforeEach
    void setUp() throws Exception {
        if (userRepository.findByEmail("testdev@kintaiflow.jp").isEmpty()) {
            Department dept = departmentRepository.findByCode("ENG").orElseThrow();
            WorkShift shift = workShiftRepository.findByIsDefaultTrue().orElseThrow();
            userRepository.save(User.builder()
                    .employeeCode("TEST01")
                    .email("testdev@kintaiflow.jp")
                    .passwordHash(passwordEncoder.encode("Password123!"))
                    .fullName("Test Developer")
                    .role(Role.EMPLOYEE)
                    .department(dept)
                    .shift(shift)
                    .annualLeaveBalance(BigDecimal.valueOf(12.0))
                    .build());
        }

        MvcResult res = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"testdev@kintaiflow.jp","password":"Password123!"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andReturn();

        JsonNode root = objectMapper.readTree(res.getResponse().getContentAsString());
        devToken = root.path("data").path("accessToken").asText();
    }

    @Test
    @DisplayName("Authenticated employee can fetch profile, check-in, check-out, and export PDF")
    void endToEndAttendanceAndPdfExport() throws Exception {
        mockMvc.perform(get("/api/v1/auth/me")
                        .header("Authorization", "Bearer " + devToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.employeeCode").value("TEST01"));

        mockMvc.perform(post("/api/v1/attendance/check-in")
                        .header("Authorization", "Bearer " + devToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"note\":\"Integration test check-in\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.checkInTime").exists());

        mockMvc.perform(post("/api/v1/attendance/check-out")
                        .header("Authorization", "Bearer " + devToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"note\":\"Done\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.checkOutTime").exists());

        mockMvc.perform(get("/api/v1/reports/personal-pdf")
                        .header("Authorization", "Bearer " + devToken))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("Employee cannot access HR monthly Excel export endpoint")
    void employeeForbiddenFromHrExcelExport() throws Exception {
        mockMvc.perform(get("/api/v1/reports/monthly-excel")
                        .header("Authorization", "Bearer " + devToken))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Invalid yearMonth query returns 400 BAD_REQUEST instead of 500")
    void invalidYearMonthReturnsBadRequest() throws Exception {
        mockMvc.perform(get("/api/v1/attendance/monthly?yearMonth=2026-99")
                        .header("Authorization", "Bearer " + devToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_DATE_FORMAT"));
    }

    @Test
    @DisplayName("Full 2-level leave approval flow updates balance and allows HR Excel export")
    void fullTwoLevelApprovalAndExcelExport() throws Exception {
        Department dept = departmentRepository.findByCode("ENG").orElseThrow();
        WorkShift shift = workShiftRepository.findByIsDefaultTrue().orElseThrow();

        if (userRepository.findByEmail("testmgr@kintaiflow.jp").isEmpty()) {
            userRepository.save(User.builder()
                    .employeeCode("TESTMGR")
                    .email("testmgr@kintaiflow.jp")
                    .passwordHash(passwordEncoder.encode("Password123!"))
                    .fullName("Test Manager")
                    .role(Role.MANAGER)
                    .department(dept)
                    .shift(shift)
                    .annualLeaveBalance(BigDecimal.valueOf(12.0))
                    .build());
        }
        if (userRepository.findByEmail("testhr@kintaiflow.jp").isEmpty()) {
            userRepository.save(User.builder()
                    .employeeCode("TESTHR")
                    .email("testhr@kintaiflow.jp")
                    .passwordHash(passwordEncoder.encode("Password123!"))
                    .fullName("Test HR")
                    .role(Role.HR_ADMIN)
                    .department(dept)
                    .shift(shift)
                    .annualLeaveBalance(BigDecimal.valueOf(15.0))
                    .build());
        }

        String mgrToken = loginAndGetToken("testmgr@kintaiflow.jp");
        String hrToken = loginAndGetToken("testhr@kintaiflow.jp");

        // Employee submits 1-day paid leave for a future Monday (2027-02-01)
        MvcResult createRes = mockMvc.perform(post("/api/v1/requests")
                        .header("Authorization", "Bearer " + devToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"requestType":"PAID_LEAVE","startDate":"2027-02-01","endDate":"2027-02-01","reason":"E2E test leave"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("PENDING_MANAGER"))
                .andReturn();

        long reqId = objectMapper.readTree(createRes.getResponse().getContentAsString())
                .path("data").path("id").asLong();

        // Manager approves (Level 1)
        mockMvc.perform(post("/api/v1/requests/" + reqId + "/approve")
                        .header("Authorization", "Bearer " + mgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"comment\":\"Approved by manager\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("PENDING_HR"));

        // HR approves (Level 2)
        mockMvc.perform(post("/api/v1/requests/" + reqId + "/approve")
                        .header("Authorization", "Bearer " + hrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"comment\":\"Approved by HR\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("APPROVED"));

        // Check leave balance deducted from 12.0 -> 11.0
        mockMvc.perform(get("/api/v1/auth/me")
                        .header("Authorization", "Bearer " + devToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.annualLeaveBalance").value(11.0));

        // HR exports monthly Excel
        mockMvc.perform(get("/api/v1/reports/monthly-excel?yearMonth=2027-02")
                        .header("Authorization", "Bearer " + hrToken))
                .andExpect(status().isOk());
    }

    private String loginAndGetToken(String email) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"Password123!\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString())
                .path("data").path("accessToken").asText();
    }
}
