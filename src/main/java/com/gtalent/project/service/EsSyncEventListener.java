package com.gtalent.project.service;

import com.gtalent.project.model.Payment;
import com.gtalent.project.model.PaymentDoc;
import com.gtalent.project.model.Student;
import com.gtalent.project.model.StudentDoc;
import com.gtalent.project.repository.PaymentEsRepository;
import com.gtalent.project.repository.PaymentRepository;
import com.gtalent.project.repository.StudentEsRepository;
import com.gtalent.project.repository.StudentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Slf4j
@Component
@Profile("!compose-test")
@RequiredArgsConstructor
public class EsSyncEventListener {

    public record StudentSyncEvent(Long studentId) {}
    public record PaymentSyncEvent(Long paymentId) {}

    private final StudentRepository studentRepository;
    private final StudentEsRepository studentEsRepository;
    private final PaymentRepository paymentRepository;
    private final PaymentEsRepository paymentEsRepository;

    @Async("esSyncExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleStudentSync(StudentSyncEvent event) {
        try {
            Student s = studentRepository.findById(event.studentId()).orElse(null);
            if (s == null) {
                studentEsRepository.deleteById(event.studentId());
                return;
            }
            studentEsRepository.save(StudentDoc.builder()
                    .id(s.getId()).name(s.getName()).schoolName(s.getSchoolName())
                    .gradeLevel(s.getGradeLevel()).parentPhone(s.getParentPhone())
                    .parentName(s.getParentName()).status(s.getStatus().name()).build());
        } catch (Exception e) {
            log.error("ES 學生同步失敗: {}", e.getMessage());
        }
    }

    @Async("esSyncExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handlePaymentSync(PaymentSyncEvent event) {
        try {
            Payment p = paymentRepository.findById(event.paymentId()).orElse(null);
            if (p == null) {
                paymentEsRepository.deleteById(event.paymentId());
                return;
            }
            paymentEsRepository.save(PaymentDoc.builder()
                    .id(p.getId()).invoiceId(p.getInvoice().getId()).studentId(p.getStudent().getId())
                    .studentName(p.getStudent().getName()).receiptNo(p.getReceiptNo())
                    .payMethod(p.getPayMethod().name()).transferLastFive(p.getTransferLastFive())
                    .amount(p.getAmount()).note(p.getNote()).receivedAt(p.getReceivedAt()).build());
        } catch (Exception e) {
            log.error("ES 收款同步失敗: {}", e.getMessage());
        }
    }
}
