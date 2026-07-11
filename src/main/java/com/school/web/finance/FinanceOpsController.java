package com.school.web.finance;

import com.school.domain.finance.Expense;
import com.school.domain.finance.FeePayment;
import com.school.domain.finance.GovAllocation;
import com.school.domain.finance.OtherIncome;
import com.school.domain.finance.PromissoryNote;
import com.school.domain.finance.Supplier;
import com.school.domain.finance.SupplierInvoice;
import com.school.domain.finance.SupplierPayment;
import com.school.repository.core.TermRepository;
import com.school.repository.finance.ExpenseRepository;
import com.school.repository.finance.GovAllocationRepository;
import com.school.repository.finance.LedgerAccountRepository;
import com.school.repository.finance.OtherIncomeRepository;
import com.school.repository.finance.PromissoryNoteRepository;
import com.school.repository.finance.SupplierInvoiceRepository;
import com.school.repository.finance.SupplierPaymentRepository;
import com.school.repository.finance.SupplierRepository;
import com.school.repository.student.StudentRepository;
import com.school.service.finance.CollectionService;
import com.school.service.finance.FeesService;
import org.springframework.format.annotation.DateTimeFormat;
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
import java.util.Map;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/finance")
@PreAuthorize("hasAnyRole('SCHOOL_ADMIN','ACCOUNTANT')")
public class FinanceOpsController {

    private final GovAllocationRepository govAllocationRepository;
    private final PromissoryNoteRepository promissoryNoteRepository;
    private final OtherIncomeRepository otherIncomeRepository;
    private final ExpenseRepository expenseRepository;
    private final SupplierRepository supplierRepository;
    private final SupplierInvoiceRepository supplierInvoiceRepository;
    private final SupplierPaymentRepository supplierPaymentRepository;
    private final LedgerAccountRepository ledgerAccountRepository;
    private final StudentRepository studentRepository;
    private final TermRepository termRepository;
    private final FeesService feesService;
    private final CollectionService collectionService;

    public FinanceOpsController(GovAllocationRepository govAllocationRepository,
                                PromissoryNoteRepository promissoryNoteRepository,
                                OtherIncomeRepository otherIncomeRepository, ExpenseRepository expenseRepository,
                                SupplierRepository supplierRepository,
                                SupplierInvoiceRepository supplierInvoiceRepository,
                                SupplierPaymentRepository supplierPaymentRepository,
                                LedgerAccountRepository ledgerAccountRepository,
                                StudentRepository studentRepository, TermRepository termRepository,
                                FeesService feesService, CollectionService collectionService) {
        this.govAllocationRepository = govAllocationRepository;
        this.promissoryNoteRepository = promissoryNoteRepository;
        this.otherIncomeRepository = otherIncomeRepository;
        this.expenseRepository = expenseRepository;
        this.supplierRepository = supplierRepository;
        this.supplierInvoiceRepository = supplierInvoiceRepository;
        this.supplierPaymentRepository = supplierPaymentRepository;
        this.ledgerAccountRepository = ledgerAccountRepository;
        this.studentRepository = studentRepository;
        this.termRepository = termRepository;
        this.feesService = feesService;
        this.collectionService = collectionService;
    }

    // ----- Gov allocations -----

    @GetMapping("/gov-allocations")
    public String govAllocations(Model model) {
        model.addAttribute("allocations", govAllocationRepository.findAllByOrderByDateDesc());
        model.addAttribute("terms", termRepository.findAll());
        model.addAttribute("currentTerm", feesService.currentTerm());
        return "finance/gov-allocations";
    }

    @PostMapping("/gov-allocations")
    public String addGovAllocation(@RequestParam Long termId, @RequestParam BigDecimal amount,
                                   @RequestParam(required = false) Integer studentsCount,
                                   @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                                   @RequestParam(required = false) String remarks, RedirectAttributes redirect) {
        GovAllocation allocation = new GovAllocation();
        allocation.setTerm(termRepository.getReferenceById(termId));
        allocation.setAmount(amount);
        allocation.setStudentsCount(studentsCount);
        if (date != null) {
            allocation.setDate(date);
        }
        allocation.setRemarks(remarks);
        govAllocationRepository.save(allocation);
        redirect.addFlashAttribute("toast", "Capitation receipt recorded");
        return "redirect:/finance/gov-allocations";
    }

    // ----- Promissory notes -----

    @GetMapping("/promissory")
    public String promissory(Model model) {
        model.addAttribute("notes", promissoryNoteRepository.findAllByOrderByPromisedDate());
        model.addAttribute("students", activeStudents());
        return "finance/promissory";
    }

    @PostMapping("/promissory")
    public String addPromissory(@RequestParam Long studentId, @RequestParam BigDecimal amount,
                                @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate promisedDate,
                                @RequestParam(required = false) String remarks, RedirectAttributes redirect) {
        PromissoryNote note = new PromissoryNote();
        note.setStudent(studentRepository.getReferenceById(studentId));
        note.setAmount(amount);
        note.setPromisedDate(promisedDate);
        note.setRemarks(remarks);
        promissoryNoteRepository.save(note);
        redirect.addFlashAttribute("toast", "Promissory note recorded");
        return "redirect:/finance/promissory";
    }

    @PostMapping("/promissory/{id}/status")
    public String promissoryStatus(@PathVariable Long id, @RequestParam PromissoryNote.Status status,
                                   RedirectAttributes redirect) {
        PromissoryNote note = promissoryNoteRepository.findById(id).orElseThrow();
        note.setStatus(status);
        promissoryNoteRepository.save(note);
        redirect.addFlashAttribute("toast", "Note marked " + status.name().toLowerCase());
        return "redirect:/finance/promissory";
    }

    // ----- Collect income -----

    @GetMapping("/income")
    public String income(Model model) {
        model.addAttribute("incomes", otherIncomeRepository.findAllByOrderByDateDesc());
        model.addAttribute("ledgers", ledgerAccountRepository.findByTypeOrderByCode(
                com.school.domain.finance.LedgerAccount.Type.INCOME));
        return "finance/income";
    }

    @PostMapping("/income")
    public String addIncome(@RequestParam String source, @RequestParam BigDecimal amount,
                            @RequestParam(required = false) Long ledgerAccountId,
                            @RequestParam FeePayment.Mode mode,
                            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                            @RequestParam(required = false) String remarks, RedirectAttributes redirect) {
        OtherIncome income = new OtherIncome();
        income.setSource(source);
        income.setAmount(amount);
        income.setLedgerAccount(ledgerAccountId != null
                ? ledgerAccountRepository.getReferenceById(ledgerAccountId) : null);
        income.setMode(mode);
        if (date != null) {
            income.setDate(date);
        }
        income.setRemarks(remarks);
        otherIncomeRepository.save(income);
        redirect.addFlashAttribute("toast", "Income recorded");
        return "redirect:/finance/income";
    }

    // ----- Expenses -----

    @GetMapping("/expenses")
    public String expenses(Model model) {
        model.addAttribute("expenses", expenseRepository.findAllByOrderByDateDesc());
        model.addAttribute("ledgers", ledgerAccountRepository.findByTypeOrderByCode(
                com.school.domain.finance.LedgerAccount.Type.EXPENSE));
        return "finance/expenses";
    }

    @PostMapping("/expenses")
    public String addExpense(@RequestParam String payee, @RequestParam BigDecimal amount,
                             @RequestParam(required = false) Long ledgerAccountId,
                             @RequestParam FeePayment.Mode mode,
                             @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                             @RequestParam(required = false) String remarks, RedirectAttributes redirect) {
        Expense expense = new Expense();
        expense.setVoucherNo(collectionService.nextVoucherNo());
        expense.setPayee(payee);
        expense.setAmount(amount);
        expense.setLedgerAccount(ledgerAccountId != null
                ? ledgerAccountRepository.getReferenceById(ledgerAccountId) : null);
        expense.setMode(mode);
        if (date != null) {
            expense.setDate(date);
        }
        expense.setRemarks(remarks);
        expenseRepository.save(expense);
        redirect.addFlashAttribute("toast", "Expense recorded — voucher " + expense.getVoucherNo());
        return "redirect:/finance/expenses";
    }

    // ----- Pay suppliers -----

    @GetMapping("/suppliers")
    public String suppliers(Model model) {
        var invoices = supplierInvoiceRepository.findAllWithSupplier();
        Map<Long, BigDecimal> paid = invoices.stream().collect(Collectors.toMap(
                SupplierInvoice::getId, i -> supplierPaymentRepository.paidForInvoice(i.getId())));
        model.addAttribute("suppliers", supplierRepository.findAllByOrderByName());
        model.addAttribute("invoices", invoices);
        model.addAttribute("paid", paid);
        return "finance/suppliers";
    }

    @PostMapping("/suppliers")
    public String addSupplier(@RequestParam String name, @RequestParam(required = false) String phone,
                              @RequestParam(required = false) String email,
                              @RequestParam(required = false) String kraPin, RedirectAttributes redirect) {
        Supplier supplier = new Supplier();
        supplier.setName(name);
        supplier.setPhone(phone);
        supplier.setEmail(email);
        supplier.setKraPin(kraPin);
        supplierRepository.save(supplier);
        redirect.addFlashAttribute("toast", "Supplier added");
        return "redirect:/finance/suppliers";
    }

    @PostMapping("/suppliers/invoices")
    public String addSupplierInvoice(@RequestParam Long supplierId, @RequestParam String invoiceNo,
                                     @RequestParam BigDecimal amount,
                                     @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                                     @RequestParam(required = false) String description,
                                     RedirectAttributes redirect) {
        SupplierInvoice invoice = new SupplierInvoice();
        invoice.setSupplier(supplierRepository.getReferenceById(supplierId));
        invoice.setInvoiceNo(invoiceNo);
        invoice.setAmount(amount);
        if (date != null) {
            invoice.setDate(date);
        }
        invoice.setDescription(description);
        supplierInvoiceRepository.save(invoice);
        redirect.addFlashAttribute("toast", "Supplier invoice recorded");
        return "redirect:/finance/suppliers";
    }

    @PostMapping("/suppliers/payments")
    public String paySupplier(@RequestParam Long supplierInvoiceId, @RequestParam BigDecimal amount,
                              @RequestParam FeePayment.Mode mode,
                              @RequestParam(required = false) String reference, RedirectAttributes redirect) {
        SupplierPayment payment = new SupplierPayment();
        payment.setSupplierInvoice(supplierInvoiceRepository.getReferenceById(supplierInvoiceId));
        payment.setAmount(amount);
        payment.setMode(mode);
        payment.setReference(reference);
        supplierPaymentRepository.save(payment);
        redirect.addFlashAttribute("toast", "Supplier payment recorded");
        return "redirect:/finance/suppliers";
    }

    private java.util.List<com.school.domain.student.Student> activeStudents() {
        return studentRepository.findAll().stream()
                .filter(s -> s.getStatus() == com.school.domain.student.Student.Status.ACTIVE)
                .sorted(Comparator.comparing(com.school.domain.student.Student::getAdmNo))
                .toList();
    }
}
