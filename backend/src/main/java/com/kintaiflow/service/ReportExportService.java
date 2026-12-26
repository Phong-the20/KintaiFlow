package com.kintaiflow.service;

import com.kintaiflow.entity.AttendanceRecord;
import com.kintaiflow.entity.User;
import com.kintaiflow.repository.AttendanceRecordRepository;
import com.kintaiflow.repository.UserRepository;
import com.lowagie.text.Document;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ReportExportService {

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");

    private final UserRepository userRepository;
    private final AttendanceRecordRepository attendanceRepository;

    @Transactional(readOnly = true)
    public byte[] exportMonthlyExcel(String yearMonthStr) {
        YearMonth ym = YearMonth.parse(yearMonthStr);
        LocalDate start = ym.atDay(1);
        LocalDate end = ym.atEndOfMonth();

        List<User> users = userRepository.findAllByOrderByEmployeeCodeAsc();
        Map<Long, List<AttendanceRecord>> recordsByUser = attendanceRepository
                .findByWorkDateBetweenOrderByWorkDateAsc(start, end)
                .stream()
                .collect(Collectors.groupingBy(r -> r.getUser().getId()));

        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("Kintai_" + yearMonthStr);

            CellStyle headerStyle = wb.createCellStyle();
            org.apache.poi.ss.usermodel.Font headerFont = wb.createFont();
            headerFont.setBold(true);
            headerStyle.setFont(headerFont);
            headerStyle.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);

            String[] headers = {
                    "Employee Code", "Full Name", "Department", "Work Days",
                    "Worked Hours", "Normal OT (h)", "Night OT (h)", "Holiday OT (h)",
                    "Late (mins)", "Leave Balance (days)"
            };

            Row headerRow = sheet.createRow(0);
            for (int i = 0; i < headers.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(headers[i]);
                cell.setCellStyle(headerStyle);
            }

            int rowIdx = 1;
            for (User u : users) {
                List<AttendanceRecord> recs = recordsByUser.getOrDefault(u.getId(), List.of());
                int workDays = (int) recs.stream().filter(r -> r.getCheckInTime() != null).count();
                double workedH = recs.stream().mapToInt(AttendanceRecord::getWorkedMinutes).sum() / 60.0;
                double otH = recs.stream().mapToInt(AttendanceRecord::getOvertimeMinutes).sum() / 60.0;
                double nightH = recs.stream().mapToInt(AttendanceRecord::getNightOvertimeMinutes).sum() / 60.0;
                double holH = recs.stream().mapToInt(AttendanceRecord::getHolidayOvertimeMinutes).sum() / 60.0;
                int lateMins = recs.stream().mapToInt(AttendanceRecord::getLateMinutes).sum();

                Row row = sheet.createRow(rowIdx++);
                row.createCell(0).setCellValue(u.getEmployeeCode());
                row.createCell(1).setCellValue(u.getFullName());
                row.createCell(2).setCellValue(u.getDepartment() != null ? u.getDepartment().getName() : "-");
                row.createCell(3).setCellValue(workDays);
                row.createCell(4).setCellValue(round2(workedH));
                row.createCell(5).setCellValue(round2(otH));
                row.createCell(6).setCellValue(round2(nightH));
                row.createCell(7).setCellValue(round2(holH));
                row.createCell(8).setCellValue(lateMins);
                row.createCell(9).setCellValue(u.getAnnualLeaveBalance().doubleValue());
            }

            for (int i = 0; i < headers.length; i++) {
                sheet.autoSizeColumn(i);
            }
            wb.write(out);
            return out.toByteArray();
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to generate Excel report", ex);
        }
    }

    @Transactional(readOnly = true)
    public byte[] exportPersonalPdf(Long userId, String yearMonthStr) {
        YearMonth ym = YearMonth.parse(yearMonthStr);
        User user = userRepository.findById(userId).orElseThrow();
        List<AttendanceRecord> records = attendanceRepository
                .findByUserIdAndWorkDateBetweenOrderByWorkDateAsc(userId, ym.atDay(1), ym.atEndOfMonth());

        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document doc = new Document(PageSize.A4, 36, 36, 36, 36);
            PdfWriter.getInstance(doc, out);
            doc.open();

            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16);
            Font metaFont = FontFactory.getFont(FontFactory.HELVETICA, 10);
            Font thFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, Color.WHITE);
            Font tdFont = FontFactory.getFont(FontFactory.HELVETICA, 9);

            doc.add(new Paragraph("KintaiFlow - Monthly Attendance Sheet (" + yearMonthStr + ")", titleFont));
            doc.add(new Paragraph("Employee: " + user.getEmployeeCode() + " - " + user.getFullName(), metaFont));
            doc.add(new Paragraph("Department: " + (user.getDepartment() != null ? user.getDepartment().getName() : "-"), metaFont));
            doc.add(new Paragraph(" "));

            PdfPTable table = new PdfPTable(6);
            table.setWidthPercentage(100);
            String[] cols = {"Date", "Check-In", "Check-Out", "Worked (h)", "OT (m)", "Status"};
            for (String col : cols) {
                PdfPCell cell = new PdfPCell(new Phrase(col, thFont));
                cell.setBackgroundColor(new Color(30, 58, 138));
                cell.setPadding(6);
                table.addCell(cell);
            }

            for (AttendanceRecord r : records) {
                table.addCell(new Phrase(r.getWorkDate().toString(), tdFont));
                table.addCell(new Phrase(r.getCheckInTime() != null ? r.getCheckInTime().format(TIME_FMT) : "-", tdFont));
                table.addCell(new Phrase(r.getCheckOutTime() != null ? r.getCheckOutTime().format(TIME_FMT) : "-", tdFont));
                table.addCell(new Phrase(String.valueOf(round2(r.getWorkedMinutes() / 60.0)), tdFont));
                int ot = r.getOvertimeMinutes() + r.getNightOvertimeMinutes() + r.getHolidayOvertimeMinutes();
                table.addCell(new Phrase(String.valueOf(ot), tdFont));
                table.addCell(new Phrase(r.getStatus().name(), tdFont));
            }

            doc.add(table);
            doc.close();
            return out.toByteArray();
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to generate PDF report", ex);
        }
    }

    private double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}
