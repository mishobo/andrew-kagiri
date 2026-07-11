package com.school.domain.finance;

import com.school.domain.core.TenantEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import org.hibernate.annotations.Filter;

@Entity
@Table(name = "finance_settings")
@Filter(name = TenantEntity.TENANT_FILTER)
public class FinanceSettings extends TenantEntity {

    public enum ReceiptFormat { THERMAL, A4 }

    @Enumerated(EnumType.STRING)
    @Column(name = "receipt_format", nullable = false, length = 10)
    private ReceiptFormat receiptFormat = ReceiptFormat.THERMAL;

    @Column(name = "receipt_prefix", nullable = false, length = 10)
    private String receiptPrefix = "RCT";

    @Column(name = "next_receipt_no", nullable = false)
    private long nextReceiptNo = 1;

    @Column(name = "next_voucher_no", nullable = false)
    private long nextVoucherNo = 1;

    public ReceiptFormat getReceiptFormat() { return receiptFormat; }
    public void setReceiptFormat(ReceiptFormat receiptFormat) { this.receiptFormat = receiptFormat; }
    public String getReceiptPrefix() { return receiptPrefix; }
    public void setReceiptPrefix(String receiptPrefix) { this.receiptPrefix = receiptPrefix; }
    public long getNextReceiptNo() { return nextReceiptNo; }
    public void setNextReceiptNo(long nextReceiptNo) { this.nextReceiptNo = nextReceiptNo; }
    public long getNextVoucherNo() { return nextVoucherNo; }
    public void setNextVoucherNo(long nextVoucherNo) { this.nextVoucherNo = nextVoucherNo; }
}
