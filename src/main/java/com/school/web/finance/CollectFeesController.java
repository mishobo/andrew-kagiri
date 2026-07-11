package com.school.web.finance;

import com.school.domain.finance.FeePayment;
import com.school.repository.core.TermRepository;
import com.school.repository.finance.BankAccountRepository;
import com.school.repository.finance.FeePaymentRepository;
import com.school.repository.student.StudentRepository;
import com.school.service.finance.CollectionService;
import com.school.service.finance.FeesService;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

@Controller
@RequestMapping("/finance/collect")
@PreAuthorize("hasAnyRole('SCHOOL_ADMIN','ACCOUNTANT')")
public class CollectFeesController {

    private final CollectionService collectionService;
    private final FeesService feesService;
    private final com.school.util.ListExporter listExporter;
    private final FeePaymentRepository paymentRepository;
    private final StudentRepository studentRepository;
    private final TermRepository termRepository;
    private final BankAccountRepository bankAccountRepository;

    public CollectFeesController(CollectionService collectionService, FeesService feesService,
                                 FeePaymentRepository paymentRepository, StudentRepository studentRepository,
                                 TermRepository termRepository, BankAccountRepository bankAccountRepository,
                                 com.school.util.ListExporter listExporter) {
        this.listExporter = listExporter;
        this.collectionService = collectionService;
        this.feesService = feesService;
        this.paymentRepository = paymentRepository;
        this.studentRepository = studentRepository;
        this.termRepository = termRepository;
        this.bankAccountRepository = bankAccountRepository;
    }

    @GetMapping
    public String collect(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                          @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                          Model model) {
        LocalDate effectiveTo = to != null ? to : LocalDate.now();
        LocalDate effectiveFrom = from != null ? from : effectiveTo.minusDays(30);
        model.addAttribute("from", effectiveFrom);
        model.addAttribute("to", effectiveTo);
        model.addAttribute("payments", paymentRepository.findBetween(effectiveFrom, effectiveTo));
        model.addAttribute("total", paymentRepository.totalBetween(effectiveFrom, effectiveTo));
        model.addAttribute("students", studentRepository.findAll().stream()
                .filter(s -> s.getStatus() == com.school.domain.student.Student.Status.ACTIVE)
                .sorted(Comparator.comparing(com.school.domain.student.Student::getAdmNo)).toList());
        model.addAttribute("terms", termRepository.findAll());
        model.addAttribute("currentTerm", feesService.currentTerm());
        model.addAttribute("bankAccounts", bankAccountRepository.findAllByOrderByName());
        return "finance/collect";
    }

    @PostMapping
    public String collectPayment(@RequestParam Long studentId, @RequestParam Long termId,
                                 @RequestParam BigDecimal amount,
                                 @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                                 @RequestParam FeePayment.Mode mode,
                                 @RequestParam(required = false) String reference,
                                 @RequestParam(required = false) Long bankAccountId,
                                 RedirectAttributes redirect) {
        FeePayment payment = collectionService.collect(studentId, termId, amount, date, mode,
                reference, bankAccountId);
        redirect.addFlashAttribute("toast", "Payment received — receipt " + payment.getReceiptNo());
        redirect.addFlashAttribute("receiptId", payment.getId());
        return "redirect:/finance/collect";
    }

    @GetMapping("/{id}/receipt")
    public ResponseEntity<byte[]> receipt(@PathVariable Long id) {
        FeePayment payment = paymentRepository.findById(id).orElseThrow();
        byte[] pdf = collectionService.receiptPdf(id);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "inline; filename=\"" + payment.getReceiptNo() + ".pdf\"")
                .body(pdf);
    }

    @GetMapping("/export")
    public void export(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                       @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                       @RequestParam(defaultValue = "csv") String format,
                       @org.springframework.security.core.annotation.AuthenticationPrincipal com.school.security.AppUserDetails user,
                       HttpServletResponse response) {
        LocalDate effectiveTo = to != null ? to : LocalDate.now();
        LocalDate effectiveFrom = from != null ? from : effectiveTo.minusDays(30);
        List<FeePayment> payments = paymentRepository.findBetween(effectiveFrom, effectiveTo);
        listExporter.write(response, format, "fee-payments", "Fee Payments", user.getSchoolName(),
                List.of("Receipt No", "Date", "ADM No", "Student", "Class", "Amount", "Mode", "Reference"),
                payments, p -> List.of(p.getReceiptNo(), p.getDate(), p.getStudent().getAdmNo(),
                        p.getStudent().getName(), p.getStudent().getSchoolClass().getName(),
                        p.getAmount(), p.getMode(),
                        p.getReference() != null ? p.getReference() : ""));
    }
}
