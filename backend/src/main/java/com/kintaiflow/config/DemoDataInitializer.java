package com.kintaiflow.config;

import com.kintaiflow.entity.*;
import com.kintaiflow.entity.enums.RequestStatus;
import com.kintaiflow.entity.enums.RequestType;
import com.kintaiflow.entity.enums.Role;
import com.kintaiflow.repository.*;
import com.kintaiflow.service.AttendanceCalculationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

@Slf4j
@Component
@Profile("!test")
@RequiredArgsConstructor
public class DemoDataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final DepartmentRepository departmentRepository;
    private final WorkShiftRepository workShiftRepository;
    private final AttendanceRecordRepository attendanceRepository;
    private final LeaveOtRequestRepository requestRepository;
    private final ApprovalHistoryRepository historyRepository;
    private final AttendanceCalculationService calculationService;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(String... args) {
        if (userRepository.count() > 0) {
            return;
        }

        Department engDept = departmentRepository.findByCode("ENG").orElseThrow();
        Department hrDept = departmentRepository.findByCode("HR").orElseThrow();
        Department qaDept = departmentRepository.findByCode("QA").orElseThrow();
        WorkShift stdShift = workShiftRepository.findByIsDefaultTrue().orElseThrow();

        String defaultHash = passwordEncoder.encode("Password123!");

        User hr = userRepository.save(User.builder()
                .employeeCode("EMP001")
                .email("hr@kintaiflow.jp")
                .passwordHash(defaultHash)
                .fullName("Sato Yuki")
                .fullNameJa("佐藤 ユキ")
                .role(Role.HR_ADMIN)
                .department(hrDept)
                .shift(stdShift)
                .annualLeaveBalance(BigDecimal.valueOf(15.0))
                .build());

        User manager = userRepository.save(User.builder()
                .employeeCode("EMP002")
                .email("manager@kintaiflow.jp")
                .passwordHash(defaultHash)
                .fullName("Tanaka Kenji")
                .fullNameJa("田中 健二")
                .role(Role.MANAGER)
                .department(engDept)
                .shift(stdShift)
                .annualLeaveBalance(BigDecimal.valueOf(14.0))
                .build());

        User dev = userRepository.save(User.builder()
                .employeeCode("EMP003")
                .email("dev@kintaiflow.jp")
                .passwordHash(defaultHash)
                .fullName("Tran The Phong")
                .fullNameJa("チャン・テー・フォン")
                .role(Role.EMPLOYEE)
                .department(engDept)
                .shift(stdShift)
                .annualLeaveBalance(BigDecimal.valueOf(12.0))
                .build());

        User qa = userRepository.save(User.builder()
                .employeeCode("EMP004")
                .email("qa@kintaiflow.jp")
                .passwordHash(defaultHash)
                .fullName("Suzuki Haruka")
                .fullNameJa("鈴木 ハルカ")
                .role(Role.EMPLOYEE)
                .department(qaDept)
                .shift(stdShift)
                .annualLeaveBalance(BigDecimal.valueOf(12.0))
                .build());

        engDept.setManagerId(manager.getId());
        hrDept.setManagerId(hr.getId());
        departmentRepository.saveAll(List.of(engDept, hrDept));

        // Seed past 5 weekdays of attendance for dev & manager
        LocalDate cursor = LocalDate.now().minusDays(1);
        int seeded = 0;
        while (seeded < 5) {
            if (!calculationService.isWeekend(cursor)) {
                AttendanceRecord devRec = AttendanceRecord.builder()
                        .user(dev)
                        .workDate(cursor)
                        .checkInTime(LocalDateTime.of(cursor, seeded == 2 ? LocalTime.of(9, 18) : LocalTime.of(8, 55)))
                        .checkOutTime(LocalDateTime.of(cursor, seeded == 0 ? LocalTime.of(19, 30) : LocalTime.of(18, 10)))
                        .note(seeded == 2 ? "Train delay" : null)
                        .build();
                calculationService.calculateAndApply(devRec, stdShift, false);
                attendanceRepository.save(devRec);

                AttendanceRecord mgrRec = AttendanceRecord.builder()
                        .user(manager)
                        .workDate(cursor)
                        .checkInTime(LocalDateTime.of(cursor, LocalTime.of(8, 50)))
                        .checkOutTime(LocalDateTime.of(cursor, LocalTime.of(18, 45)))
                        .build();
                calculationService.calculateAndApply(mgrRec, stdShift, false);
                attendanceRepository.save(mgrRec);
                seeded++;
            }
            cursor = cursor.minusDays(1);
        }

        // Seed sample pending request from dev
        LocalDate nextWorkDay = LocalDate.now().plusDays(3);
        while (calculationService.isWeekend(nextWorkDay)) {
            nextWorkDay = nextWorkDay.plusDays(1);
        }
        LeaveOtRequest sampleReq = requestRepository.save(LeaveOtRequest.builder()
                .user(dev)
                .requestType(RequestType.PAID_LEAVE)
                .startDate(nextWorkDay)
                .endDate(nextWorkDay)
                .durationDays(BigDecimal.ONE)
                .reason("Personal administrative procedure / 市役所での手続き")
                .status(RequestStatus.PENDING_MANAGER)
                .currentApproverRole(Role.MANAGER)
                .build());

        historyRepository.save(ApprovalHistory.builder()
                .request(sampleReq)
                .actor(dev)
                .action("SUBMITTED")
                .toStatus(RequestStatus.PENDING_MANAGER)
                .comment(sampleReq.getReason())
                .build());

        log.info("KintaiFlow demo data initialized (hr@kintaiflow.jp, manager@kintaiflow.jp, dev@kintaiflow.jp / Password123!)");
    }
}
