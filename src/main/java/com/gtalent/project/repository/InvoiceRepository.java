package com.gtalent.project.repository;

import com.gtalent.project.model.Invoice;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.Optional;

@Repository
public interface InvoiceRepository extends JpaRepository<Invoice, Long> {
    Optional<Invoice> findByInvoiceNo(String invoiceNo);
    boolean existsByStudentIdAndStatusNot(Long studentId, Invoice.InvoiceStatus status);

    /**
     * 以 SELECT ... FOR UPDATE 鎖定帳單列，直到交易結束。
     * 收款與作廢重開都必須透過此方法讀取帳單，確保同一張帳單的金額異動互相排隊、不會覆蓋彼此。
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT i FROM Invoice i WHERE i.id = :id")
    Optional<Invoice> findByIdForUpdate(@Param("id") Long id);
    Page<Invoice> findByStatus(Invoice.InvoiceStatus status, Pageable pageable);

    @Query("SELECT SUM(i.payableAmount) FROM Invoice i WHERE i.termName LIKE %:term% AND i.status != 'VOID'")
    BigDecimal sumPayableByTerm(@Param("term") String term);

    @Query("SELECT SUM(i.paidAmount) FROM Invoice i WHERE i.termName LIKE %:term% AND i.status != 'VOID'")
    BigDecimal sumPaidByTerm(@Param("term") String term);
}
