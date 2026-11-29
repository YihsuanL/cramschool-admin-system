package com.gtalent.project.service;

import com.gtalent.project.model.Payment;
import com.gtalent.project.model.ReportDto.*;
import com.gtalent.project.model.Student;
import com.gtalent.project.repository.InvoiceRepository;
import com.gtalent.project.repository.PaymentRepository;
import com.gtalent.project.repository.StudentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Service
@RequiredArgsConstructor
public class ReportService {

    private final InvoiceRepository invoiceRepository;
    private final PaymentRepository paymentRepository;
    private final StudentRepository studentRepository;

    public DashboardSummaryResponse getDashboardSummary(String month) {
        BigDecimal totalExpected = invoiceRepository.sumPayableByTerm(month);
        BigDecimal totalPaid = invoiceRepository.sumPaidByTerm(month);

        if (totalExpected == null) totalExpected = BigDecimal.ZERO;
        if (totalPaid == null) totalPaid = BigDecimal.ZERO;

        BigDecimal totalPending = totalExpected.subtract(totalPaid);
        double paidRate = totalExpected.compareTo(BigDecimal.ZERO) > 0 ?
                totalPaid.divide(totalExpected, 4, RoundingMode.HALF_UP).doubleValue() * 100 : 0.0;

        long activeStudents = studentRepository.countByStatus(Student.StudentStatus.ACTIVE);
        LocalDateTime start = LocalDateTime.of(LocalDate.now(), LocalTime.MIN);
        LocalDateTime end = LocalDateTime.of(LocalDate.now(), LocalTime.MAX);

        BigDecimal cashToday = paymentRepository.sumAmountByMethodAndDate(Payment.PaymentMethod.CASH, start, end);
        BigDecimal bankToday = paymentRepository.sumAmountByMethodAndDate(Payment.PaymentMethod.BANK_TRANSFER, start, end);

        return new DashboardSummaryResponse(
                month, totalExpected, totalPaid, totalPending, paidRate, activeStudents,
                cashToday != null ? cashToday : BigDecimal.ZERO,
                bankToday != null ? bankToday : BigDecimal.ZERO
        );
    }
}
