package com.school.repository.finance;

import com.school.domain.finance.LedgerAccount;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LedgerAccountRepository extends JpaRepository<LedgerAccount, Long> {

    List<LedgerAccount> findAllByOrderByCode();

    List<LedgerAccount> findByTypeOrderByCode(LedgerAccount.Type type);
}
