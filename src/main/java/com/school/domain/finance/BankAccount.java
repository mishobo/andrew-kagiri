package com.school.domain.finance;

import com.school.domain.core.TenantEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.Filter;

@Entity
@Table(name = "bank_accounts")
@Filter(name = TenantEntity.TENANT_FILTER)
public class BankAccount extends TenantEntity {

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false, length = 100)
    private String bank;

    @Column(name = "account_no", nullable = false, length = 40)
    private String accountNo;

    @Column(length = 100)
    private String branch;

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getBank() { return bank; }
    public void setBank(String bank) { this.bank = bank; }
    public String getAccountNo() { return accountNo; }
    public void setAccountNo(String accountNo) { this.accountNo = accountNo; }
    public String getBranch() { return branch; }
    public void setBranch(String branch) { this.branch = branch; }
}
