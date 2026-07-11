package com.school.web.finance;

import com.school.repository.core.TermRepository;
import com.school.repository.finance.ExpenseRepository;
import com.school.repository.finance.FeePaymentRepository;
import com.school.repository.finance.GovAllocationRepository;
import com.school.repository.finance.OtherIncomeRepository;
import com.school.repository.finance.StudentInvoiceItemRepository;
import com.school.service.finance.FeesService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

@Controller
@RequestMapping("/finance/reports")
@PreAuthorize("hasAnyRole('SCHOOL_ADMIN','ACCOUNTANT')")
public class FinanceReportsController {

    public record CashflowRow(String month, BigDecimal inflow, BigDecimal outflow, BigDecimal net) {}

    private final FeePaymentRepository paymentRepository;
    private final StudentInvoiceItemRepository invoiceItemRepository;
    private final ExpenseRepository expenseRepository;
    private final OtherIncomeRepository otherIncomeRepository;
    private final GovAllocationRepository govAllocationRepository;
    private final FeesService feesService;
    private final TermRepository termRepository;
    private final com.school.repository.core.SchoolClassRepository schoolClassRepository;

    public FinanceReportsController(FeePaymentRepository paymentRepository,
                                    StudentInvoiceItemRepository invoiceItemRepository,
                                    ExpenseRepository expenseRepository,
                                    OtherIncomeRepository otherIncomeRepository,
                                    GovAllocationRepository govAllocationRepository,
                                    FeesService feesService, TermRepository termRepository,
                                    com.school.repository.core.SchoolClassRepository schoolClassRepository) {
        this.paymentRepository = paymentRepository;
        this.invoiceItemRepository = invoiceItemRepository;
        this.expenseRepository = expenseRepository;
        this.otherIncomeRepository = otherIncomeRepository;
        this.govAllocationRepository = govAllocationRepository;
        this.feesService = feesService;
        this.termRepository = termRepository;
        this.schoolClassRepository = schoolClassRepository;
    }

    @GetMapping("/payments")
    public String paymentReports(@RequestParam(defaultValue = "receipts") String tab,
                                 @RequestParam(required = false) Long termId,
                                 @RequestParam(required = false) Long classId,
                                 @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                 @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                                 @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate asAt,
                                 Model model) {
        model.addAttribute("tab", tab);
        Long effectiveTerm = termId != null ? termId : feesService.currentTerm().getId();
        model.addAttribute("selectedTermId", effectiveTerm);
        model.addAttribute("selectedClassId", classId);
        model.addAttribute("terms", termRepository.findAll());
        model.addAttribute("classes", schoolClassRepository.findAllByOrderByLevelOrder());
        LocalDate effectiveTo = to != null ? to : LocalDate.now();
        LocalDate effectiveFrom = from != null ? from : effectiveTo.minusDays(30);
        model.addAttribute("from", effectiveFrom);
        model.addAttribute("to", effectiveTo);
        model.addAttribute("asAt", asAt != null ? asAt : LocalDate.now());

        switch (tab) {
            case "receipts" -> {
                model.addAttribute("payments", paymentRepository.findBetween(effectiveFrom, effectiveTo));
                model.addAttribute("total", paymentRepository.totalBetween(effectiveFrom, effectiveTo));
            }
            case "balances" -> model.addAttribute("rows", feesService.balances(effectiveTerm, classId, null));
            case "balances-as-at" -> model.addAttribute("rows",
                    feesService.balances(effectiveTerm, classId, asAt != null ? asAt : LocalDate.now()));
            case "summary" -> {
                List<FeesService.BalanceRow> rows = feesService.balances(effectiveTerm, null, null);
                var byClass = rows.stream().collect(java.util.stream.Collectors.groupingBy(
                        r -> r.student().getSchoolClass().getName(),
                        java.util.TreeMap::new,
                        java.util.stream.Collectors.teeing(
                                java.util.stream.Collectors.reducing(BigDecimal.ZERO,
                                        FeesService.BalanceRow::invoiced, BigDecimal::add),
                                java.util.stream.Collectors.reducing(BigDecimal.ZERO,
                                        FeesService.BalanceRow::paid, BigDecimal::add),
                                java.util.List::of)));
                model.addAttribute("summary", byClass);
            }
            case "arrears" -> model.addAttribute("rows",
                    feesService.balances(effectiveTerm, classId, null).stream()
                            .filter(r -> r.balance().signum() > 0)
                            .sorted(java.util.Comparator.comparing(FeesService.BalanceRow::balance).reversed())
                            .toList());
            case "voteheads" -> model.addAttribute("byVotehead",
                    invoiceItemRepository.invoicedByVotehead(effectiveTerm));
            default -> { }
        }
        return "finance/reports-payments";
    }

    @GetMapping("/accounting")
    public String accountingReports(@RequestParam(defaultValue = "income-expenditure") String tab,
                                    @RequestParam(required = false) Integer year,
                                    @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                    @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                                    Model model) {
        model.addAttribute("tab", tab);
        int effectiveYear = year != null ? year : LocalDate.now().getYear();
        model.addAttribute("year", effectiveYear);
        LocalDate effectiveTo = to != null ? to : LocalDate.now();
        LocalDate effectiveFrom = from != null ? from : effectiveTo.withDayOfYear(1);
        model.addAttribute("from", effectiveFrom);
        model.addAttribute("to", effectiveTo);

        if (tab.equals("income-expenditure")) {
            BigDecimal fees = paymentRepository.totalBetween(effectiveFrom, effectiveTo);
            BigDecimal other = otherIncomeRepository.totalBetween(effectiveFrom, effectiveTo);
            BigDecimal capitation = govAllocationRepository.totalBetween(effectiveFrom, effectiveTo);
            BigDecimal expenses = expenseRepository.totalBetween(effectiveFrom, effectiveTo);
            model.addAttribute("fees", fees);
            model.addAttribute("otherIncome", other);
            model.addAttribute("capitation", capitation);
            model.addAttribute("totalIncome", fees.add(other).add(capitation));
            model.addAttribute("totalExpenses", expenses);
            model.addAttribute("surplus", fees.add(other).add(capitation).subtract(expenses));
            model.addAttribute("expensesByLedger",
                    expenseRepository.byLedgerBetween(effectiveFrom, effectiveTo));
        } else if (tab.equals("cashflow")) {
            List<CashflowRow> rows = new ArrayList<>();
            for (int month = 1; month <= 12; month++) {
                YearMonth yearMonth = YearMonth.of(effectiveYear, month);
                LocalDate start = yearMonth.atDay(1);
                LocalDate end = yearMonth.atEndOfMonth();
                BigDecimal inflow = paymentRepository.totalBetween(start, end)
                        .add(otherIncomeRepository.totalBetween(start, end))
                        .add(govAllocationRepository.totalBetween(start, end));
                BigDecimal outflow = expenseRepository.totalBetween(start, end);
                rows.add(new CashflowRow(
                        yearMonth.getMonth().getDisplayName(java.time.format.TextStyle.SHORT,
                                java.util.Locale.ENGLISH),
                        inflow, outflow, inflow.subtract(outflow)));
            }
            model.addAttribute("cashflow", rows);
        }
        return "finance/reports-accounting";
    }
}
