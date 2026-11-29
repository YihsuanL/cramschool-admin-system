package com.gtalent.project.repository;

import com.gtalent.project.model.Payment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, Long> {
    Optional<Payment> findByReceiptNo(String receiptNo);
    Page<Payment> findAllByOrderByReceivedAtDesc(Pageable pageable);
    List<Payment> findByInvoiceId(Long invoiceId);

    @Query("SELECT SUM(p.amount) FROM Payment p WHERE p.payMethod = :method AND p.receivedAt BETWEEN :start AND :end")
    BigDecimal sumAmountByMethodAndDate(
            @Param("method") Payment.PaymentMethod method,
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end);

    List<Payment> findByReceivedAtBetween(LocalDateTime start, LocalDateTime end);
}
