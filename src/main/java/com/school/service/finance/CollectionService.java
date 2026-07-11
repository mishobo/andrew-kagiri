package com.school.service.finance;

import com.school.config.TenantContext;
import com.school.domain.finance.BankAccount;
import com.school.domain.finance.FeePayment;
import com.school.domain.finance.FinanceSettings;
import com.school.repository.core.SchoolRepository;
import com.school.repository.finance.BankAccountRepository;
import com.school.repository.finance.FeePaymentRepository;
import com.school.repository.finance.FinanceSettingsRepository;
import com.school.repository.student.StudentRepository;
import com.school.util.PdfGenerator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

@Service
public class CollectionService {

    private final FeePaymentRepository paymentRepository;
    private final FinanceSettingsRepository settingsRepository;
    private final BankAccountRepository bankAccountRepository;
    private final StudentRepository studentRepository;
    private final SchoolRepository schoolRepository;
    private final com.school.repository.core.TermRepository termRepository;
    private final FeesService feesService;
    private final PdfGenerator pdfGenerator;

    public CollectionService(FeePaymentRepository paymentRepository,
                             FinanceSettingsRepository settingsRepository,
                             BankAccountRepository bankAccountRepository,
                             StudentRepository studentRepository, SchoolRepository schoolRepository,
                             com.school.repository.core.TermRepository termRepository,
                             FeesService feesService, PdfGenerator pdfGenerator) {
        this.paymentRepository = paymentRepository;
        this.settingsRepository = settingsRepository;
        this.bankAccountRepository = bankAccountRepository;
        this.studentRepository = studentRepository;
        this.schoolRepository = schoolRepository;
        this.termRepository = termRepository;
        this.feesService = feesService;
        this.pdfGenerator = pdfGenerator;
    }

    @Transactional
    public FinanceSettings settings() {
        return settingsRepository.findFirstByOrderById().orElseGet(() ->
                settingsRepository.save(new FinanceSettings()));
    }

    @Transactional
    public FeePayment collect(Long studentId, Long termId, BigDecimal amount, LocalDate date,
                              FeePayment.Mode mode, String reference, Long bankAccountId) {
        FinanceSettings settings = settings();
        FeePayment payment = new FeePayment();
        payment.setStudent(studentRepository.getReferenceById(studentId));
        payment.setTerm(termRepository.getReferenceById(termId));
        payment.setReceiptNo("%s-%06d".formatted(settings.getReceiptPrefix(), settings.getNextReceiptNo()));
        settings.setNextReceiptNo(settings.getNextReceiptNo() + 1);
        payment.setAmount(amount);
        payment.setDate(date != null ? date : LocalDate.now());
        payment.setMode(mode);
        payment.setReference(reference);
        if (bankAccountId != null) {
            BankAccount account = bankAccountRepository.findById(bankAccountId).orElse(null);
            payment.setBankAccount(account);
        }
        return paymentRepository.save(payment);
    }

    @Transactional
    public String nextVoucherNo() {
        FinanceSettings settings = settings();
        String voucher = "PV-%05d".formatted(settings.getNextVoucherNo());
        settings.setNextVoucherNo(settings.getNextVoucherNo() + 1);
        return voucher;
    }

    /** Renders the receipt in the school's configured format (58mm thermal or A4). */
    @Transactional(readOnly = true)
    public byte[] receiptPdf(Long paymentId) {
        FeePayment payment = paymentRepository.findById(paymentId).orElseThrow();
        FinanceSettings settings = settings();
        Map<String, Object> model = new HashMap<>();
        model.put("payment", payment);
        model.put("school", schoolRepository.findById(TenantContext.require()).orElseThrow());
        model.put("balance", feesService.balance(payment.getStudent().getId(), payment.getTerm().getId()));
        String template = settings.getReceiptFormat() == FinanceSettings.ReceiptFormat.THERMAL
                ? "finance/pdf/receipt-thermal" : "finance/pdf/receipt-a4";
        return pdfGenerator.render(template, model);
    }
}
