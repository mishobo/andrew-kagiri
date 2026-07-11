package com.school.repository.finance;

import com.school.domain.finance.SupplierPayment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;

public interface SupplierPaymentRepository extends JpaRepository<SupplierPayment, Long> {

    @Query("select coalesce(sum(p.amount), 0) from SupplierPayment p where p.supplierInvoice.id = :invoiceId")
    BigDecimal paidForInvoice(@Param("invoiceId") Long invoiceId);

    List<SupplierPayment> findBySupplierInvoiceIdOrderByDate(Long invoiceId);
}
