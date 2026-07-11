package com.school.web.finance;

import com.school.domain.finance.BankAccount;
import com.school.domain.finance.FinanceSettings;
import com.school.domain.finance.LedgerAccount;
import com.school.repository.finance.BankAccountRepository;
import com.school.repository.finance.LedgerAccountRepository;
import com.school.service.finance.CollectionService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/finance/settings")
@PreAuthorize("hasAnyRole('SCHOOL_ADMIN','ACCOUNTANT')")
public class FinanceSettingsController {

    private final BankAccountRepository bankAccountRepository;
    private final LedgerAccountRepository ledgerAccountRepository;
    private final CollectionService collectionService;

    public FinanceSettingsController(BankAccountRepository bankAccountRepository,
                                     LedgerAccountRepository ledgerAccountRepository,
                                     CollectionService collectionService) {
        this.bankAccountRepository = bankAccountRepository;
        this.ledgerAccountRepository = ledgerAccountRepository;
        this.collectionService = collectionService;
    }

    @GetMapping
    public String settings(@RequestParam(defaultValue = "bank-accounts") String tab, Model model) {
        model.addAttribute("tab", tab);
        model.addAttribute("bankAccounts", bankAccountRepository.findAllByOrderByName());
        model.addAttribute("ledgerAccounts", ledgerAccountRepository.findAllByOrderByCode());
        model.addAttribute("settings", collectionService.settings());
        return "finance/settings";
    }

    @PostMapping("/bank-accounts")
    public String addBankAccount(@RequestParam String name, @RequestParam String bank,
                                 @RequestParam String accountNo, @RequestParam(required = false) String branch,
                                 RedirectAttributes redirect) {
        BankAccount account = new BankAccount();
        account.setName(name);
        account.setBank(bank);
        account.setAccountNo(accountNo);
        account.setBranch(branch);
        bankAccountRepository.save(account);
        redirect.addFlashAttribute("toast", "Bank account added");
        return "redirect:/finance/settings?tab=bank-accounts";
    }

    @PostMapping("/bank-accounts/{id}/delete")
    public String deleteBankAccount(@PathVariable Long id, RedirectAttributes redirect) {
        bankAccountRepository.deleteById(id);
        redirect.addFlashAttribute("toast", "Bank account removed");
        return "redirect:/finance/settings?tab=bank-accounts";
    }

    @PostMapping("/ledger-accounts")
    public String addLedgerAccount(@RequestParam String code, @RequestParam String name,
                                   @RequestParam LedgerAccount.Type type, RedirectAttributes redirect) {
        LedgerAccount account = new LedgerAccount();
        account.setCode(code);
        account.setName(name);
        account.setType(type);
        ledgerAccountRepository.save(account);
        redirect.addFlashAttribute("toast", "Ledger account added");
        return "redirect:/finance/settings?tab=ledger-accounts";
    }

    @PostMapping("/ledger-accounts/{id}/delete")
    public String deleteLedgerAccount(@PathVariable Long id, RedirectAttributes redirect) {
        ledgerAccountRepository.deleteById(id);
        redirect.addFlashAttribute("toast", "Ledger account removed");
        return "redirect:/finance/settings?tab=ledger-accounts";
    }

    @PostMapping("/receipt")
    public String saveReceiptSettings(@RequestParam FinanceSettings.ReceiptFormat receiptFormat,
                                      @RequestParam String receiptPrefix, RedirectAttributes redirect) {
        FinanceSettings settings = collectionService.settings();
        settings.setReceiptFormat(receiptFormat);
        settings.setReceiptPrefix(receiptPrefix.trim().toUpperCase());
        redirect.addFlashAttribute("toast", "Receipt settings saved");
        return "redirect:/finance/settings?tab=receipt";
    }
}
