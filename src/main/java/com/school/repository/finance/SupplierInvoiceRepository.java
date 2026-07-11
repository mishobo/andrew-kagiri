package com.school.repository.finance;

import com.school.domain.finance.SupplierInvoice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface SupplierInvoiceRepository extends JpaRepository<SupplierInvoice, Long> {

    @Query("select i from SupplierInvoice i join fetch i.supplier order by i.date desc")
    List<SupplierInvoice> findAllWithSupplier();
}
