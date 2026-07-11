package com.school.web.payroll;

import com.school.domain.payroll.PayTypes;
import com.school.domain.payroll.PayeBand;
import com.school.domain.payroll.PayrollRun;
import com.school.domain.payroll.PayrollSettings;
import com.school.domain.payroll.Payslip;
import com.school.domain.payroll.StaffPayProfile;
import com.school.domain.payroll.StatutorySettings;
import com.school.domain.staff.Staff;
import com.school.repository.payroll.AllowanceTypeRepository;
import com.school.repository.payroll.DeductionTypeRepository;
import com.school.repository.payroll.PayeBandRepository;
import com.school.repository.payroll.PayrollRunRepository;
import com.school.repository.payroll.PayslipRepository;
import com.school.repository.payroll.StaffAllowanceRepository;
import com.school.repository.payroll.StaffDeductionRepository;
import com.school.repository.payroll.StaffPayProfileRepository;
import com.school.repository.staff.StaffRepository;
import com.school.service.payroll.PayrollService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Controller
@RequestMapping("/payroll")
@PreAuthorize("hasAnyRole('SCHOOL_ADMIN','ACCOUNTANT')")
public class PayrollController {

    private final PayrollService payrollService;
    private final PayrollRunRepository runRepository;
    private final PayslipRepository payslipRepository;
    private final PayeBandRepository payeBandRepository;
    private final AllowanceTypeRepository allowanceTypeRepository;
    private final DeductionTypeRepository deductionTypeRepository;
    private final StaffAllowanceRepository staffAllowanceRepository;
    private final StaffDeductionRepository staffDeductionRepository;
    private final StaffPayProfileRepository payProfileRepository;
    private final StaffRepository staffRepository;

    public PayrollController(PayrollService payrollService, PayrollRunRepository runRepository,
                             PayslipRepository payslipRepository, PayeBandRepository payeBandRepository,
                             AllowanceTypeRepository allowanceTypeRepository,
                             DeductionTypeRepository deductionTypeRepository,
                             StaffAllowanceRepository staffAllowanceRepository,
                             StaffDeductionRepository staffDeductionRepository,
                             StaffPayProfileRepository payProfileRepository, StaffRepository staffRepository) {
        this.payrollService = payrollService;
        this.runRepository = runRepository;
        this.payslipRepository = payslipRepository;
        this.payeBandRepository = payeBandRepository;
        this.allowanceTypeRepository = allowanceTypeRepository;
        this.deductionTypeRepository = deductionTypeRepository;
        this.staffAllowanceRepository = staffAllowanceRepository;
        this.staffDeductionRepository = staffDeductionRepository;
        this.payProfileRepository = payProfileRepository;
        this.staffRepository = staffRepository;
    }

    @ModelAttribute("activeStaff")
    public List<Staff> activeStaff() {
        return staffRepository.findByStatusOrderByName(Staff.Status.ACTIVE);
    }

    // ----- Dashboard -----

    @GetMapping
    public String dashboard(Model model) {
        List<PayrollRun> runs = runRepository.findAllByOrderByYearDescMonthDesc();
        model.addAttribute("runs", runs);
        if (!runs.isEmpty()) {
            List<Payslip> latest = payslipRepository.findByRun(runs.get(0).getId());
            model.addAttribute("latestRun", runs.get(0));
            model.addAttribute("latestSlips", latest);
            model.addAttribute("latestGross", latest.stream().map(Payslip::getGross)
                    .reduce(BigDecimal.ZERO, BigDecimal::add));
            model.addAttribute("latestNet", latest.stream().map(Payslip::getNet)
                    .reduce(BigDecimal.ZERO, BigDecimal::add));
            model.addAttribute("latestPaye", latest.stream().map(Payslip::getPaye)
                    .reduce(BigDecimal.ZERO, BigDecimal::add));
        }
        return "payroll/dashboard";
    }

    // ----- 4-step wizard -----

    @GetMapping("/generate")
    public String generate(@RequestParam(defaultValue = "1") int step,
                           @RequestParam(required = false) Integer month,
                           @RequestParam(required = false) Integer year,
                           @RequestParam(required = false, name = "staffIds") List<Long> staffIds,
                           Model model) {
        model.addAttribute("step", step);
        model.addAttribute("month", month != null ? month : LocalDate.now().getMonthValue());
        model.addAttribute("year", year != null ? year : LocalDate.now().getYear());
        model.addAttribute("staffIds", staffIds);
        if (step == 3 && month != null && year != null) {
            Set<Long> ids = staffIds != null ? new HashSet<>(staffIds) : Set.of();
            model.addAttribute("preview", payrollService.preview(ids));
        }
        return "payroll/generate";
    }

    @PostMapping("/generate")
    public String confirmGenerate(@RequestParam int month, @RequestParam int year,
                                  @RequestParam(required = false, name = "staffIds") List<Long> staffIds,
                                  RedirectAttributes redirect) {
        try {
            PayrollRun run = payrollService.generate(month, year,
                    staffIds != null ? new HashSet<>(staffIds) : Set.of());
            redirect.addFlashAttribute("toast", "Payroll generated for " + run.periodLabel());
            return "redirect:/payroll/payslips?runId=" + run.getId();
        } catch (IllegalStateException e) {
            redirect.addFlashAttribute("toast", e.getMessage());
            return "redirect:/payroll/generate";
        }
    }

    @PostMapping("/runs/{id}/approve")
    public String approveRun(@PathVariable Long id, RedirectAttributes redirect) {
        PayrollRun run = runRepository.findById(id).orElseThrow();
        run.setStatus(PayrollRun.Status.APPROVED);
        runRepository.save(run);
        redirect.addFlashAttribute("toast", "Payroll approved");
        return "redirect:/payroll";
    }

    @PostMapping("/runs/{id}/delete")
    public String deleteRun(@PathVariable Long id, RedirectAttributes redirect) {
        runRepository.deleteById(id);
        redirect.addFlashAttribute("toast", "Payroll run deleted");
        return "redirect:/payroll";
    }

    // ----- Payslips -----

    @GetMapping("/payslips")
    public String payslips(@RequestParam(required = false) Long runId, Model model) {
        List<PayrollRun> runs = runRepository.findAllByOrderByYearDescMonthDesc();
        model.addAttribute("runs", runs);
        PayrollRun run = runId != null ? runRepository.findById(runId).orElse(null)
                : runs.isEmpty() ? null : runs.get(0);
        model.addAttribute("run", run);
        model.addAttribute("slips", run != null ? payslipRepository.findByRun(run.getId()) : List.of());
        return "payroll/payslips";
    }

    @GetMapping("/payslips/{id}/pdf")
    public ResponseEntity<byte[]> payslipPdf(@PathVariable Long id) {
        Payslip payslip = payslipRepository.findById(id).orElseThrow();
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "inline; filename=\"" + payslip.getPayslipNo() + ".pdf\"")
                .body(payrollService.payslipPdf(id));
    }

    // ----- Allowances / deductions / pay profiles -----

    @GetMapping("/allowances")
    public String allowances(Model model) {
        model.addAttribute("types", allowanceTypeRepository.findAllByOrderByName());
        model.addAttribute("assignments", staffAllowanceRepository.findAllWithDetails());
        return "payroll/allowances";
    }

    @PostMapping("/allowances/types")
    public String addAllowanceType(@RequestParam String name,
                                   @RequestParam(defaultValue = "false") boolean taxable,
                                   RedirectAttributes redirect) {
        PayTypes.AllowanceType type = new PayTypes.AllowanceType();
        type.setName(name);
        type.setTaxable(taxable);
        allowanceTypeRepository.save(type);
        redirect.addFlashAttribute("toast", "Allowance type added");
        return "redirect:/payroll/allowances";
    }

    @PostMapping("/allowances/assign")
    public String assignAllowance(@RequestParam Long staffId, @RequestParam Long typeId,
                                  @RequestParam BigDecimal amount, RedirectAttributes redirect) {
        PayTypes.StaffAllowance allowance = new PayTypes.StaffAllowance();
        allowance.setStaff(staffRepository.getReferenceById(staffId));
        allowance.setType(allowanceTypeRepository.getReferenceById(typeId));
        allowance.setAmount(amount);
        staffAllowanceRepository.save(allowance);
        redirect.addFlashAttribute("toast", "Allowance assigned");
        return "redirect:/payroll/allowances";
    }

    @PostMapping("/allowances/{id}/delete")
    public String deleteAllowance(@PathVariable Long id, RedirectAttributes redirect) {
        staffAllowanceRepository.deleteById(id);
        redirect.addFlashAttribute("toast", "Allowance removed");
        return "redirect:/payroll/allowances";
    }

    @GetMapping("/deductions")
    public String deductions(Model model) {
        model.addAttribute("types", deductionTypeRepository.findAllByOrderByName());
        model.addAttribute("assignments", staffDeductionRepository.findAllWithDetails());
        model.addAttribute("profiles", payProfileRepository.findAllWithStaff());
        return "payroll/deductions";
    }

    @PostMapping("/deductions/types")
    public String addDeductionType(@RequestParam String name, RedirectAttributes redirect) {
        PayTypes.DeductionType type = new PayTypes.DeductionType();
        type.setName(name);
        deductionTypeRepository.save(type);
        redirect.addFlashAttribute("toast", "Deduction type added");
        return "redirect:/payroll/deductions";
    }

    @PostMapping("/deductions/assign")
    public String assignDeduction(@RequestParam Long staffId, @RequestParam Long typeId,
                                  @RequestParam BigDecimal amount, RedirectAttributes redirect) {
        PayTypes.StaffDeduction deduction = new PayTypes.StaffDeduction();
        deduction.setStaff(staffRepository.getReferenceById(staffId));
        deduction.setType(deductionTypeRepository.getReferenceById(typeId));
        deduction.setAmount(amount);
        staffDeductionRepository.save(deduction);
        redirect.addFlashAttribute("toast", "Deduction assigned");
        return "redirect:/payroll/deductions";
    }

    @PostMapping("/deductions/{id}/delete")
    public String deleteDeduction(@PathVariable Long id, RedirectAttributes redirect) {
        staffDeductionRepository.deleteById(id);
        redirect.addFlashAttribute("toast", "Deduction removed");
        return "redirect:/payroll/deductions";
    }

    @PostMapping("/pay-profile")
    public String savePayProfile(@RequestParam Long staffId, @RequestParam BigDecimal basicSalary,
                                 @RequestParam(required = false) String kraPin,
                                 @RequestParam(required = false) BigDecimal pensionRate,
                                 @RequestParam(required = false) BigDecimal insurancePremium,
                                 @RequestParam(required = false) String bankName,
                                 @RequestParam(required = false) String bankAccount,
                                 RedirectAttributes redirect) {
        StaffPayProfile profile = payProfileRepository.findByStaffId(staffId).orElseGet(() -> {
            StaffPayProfile created = new StaffPayProfile();
            created.setStaff(staffRepository.getReferenceById(staffId));
            return created;
        });
        profile.setBasicSalary(basicSalary);
        profile.setKraPin(kraPin);
        if (pensionRate != null) {
            profile.setPensionRate(pensionRate);
        }
        if (insurancePremium != null) {
            profile.setInsurancePremium(insurancePremium);
        }
        profile.setBankName(bankName);
        profile.setBankAccount(bankAccount);
        payProfileRepository.save(profile);
        redirect.addFlashAttribute("toast", "Pay profile saved");
        return "redirect:/payroll/deductions";
    }

    // ----- Reliefs (view of settings) -----

    @GetMapping("/reliefs")
    public String reliefs(Model model) {
        model.addAttribute("settings", payrollService.settings());
        return "payroll/reliefs";
    }

    @PostMapping("/reliefs")
    public String saveReliefs(@RequestParam BigDecimal personalRelief,
                              @RequestParam BigDecimal insuranceReliefRate,
                              @RequestParam BigDecimal insuranceReliefCap, RedirectAttributes redirect) {
        PayrollSettings settings = payrollService.settings();
        settings.setPersonalRelief(personalRelief);
        settings.setInsuranceReliefRate(insuranceReliefRate);
        settings.setInsuranceReliefCap(insuranceReliefCap);
        redirect.addFlashAttribute("toast", "Reliefs updated");
        return "redirect:/payroll/reliefs";
    }

    // ----- Reports -----

    @GetMapping("/reports")
    public String reports(@RequestParam(defaultValue = "master") String tab,
                          @RequestParam(required = false) Long runId,
                          @RequestParam(required = false) Long staffId,
                          @RequestParam(required = false) Integer year,
                          Model model) {
        model.addAttribute("tab", tab);
        List<PayrollRun> runs = runRepository.findAllByOrderByYearDescMonthDesc();
        model.addAttribute("runs", runs);
        PayrollRun run = runId != null ? runRepository.findById(runId).orElse(null)
                : runs.isEmpty() ? null : runs.get(0);
        model.addAttribute("run", run);
        model.addAttribute("selectedStaffId", staffId);
        int effectiveYear = year != null ? year : LocalDate.now().getYear();
        model.addAttribute("year", effectiveYear);
        if (tab.equals("p9")) {
            if (staffId != null) {
                model.addAttribute("p9Slips", payslipRepository.findForStaffYear(staffId, effectiveYear));
                model.addAttribute("p9Staff", staffRepository.findById(staffId).orElse(null));
            }
        } else if (run != null) {
            model.addAttribute("slips", payslipRepository.findByRun(run.getId()));
            model.addAttribute("profiles", payProfileRepository.findAllWithStaff());
        }
        model.addAttribute("settings", payrollService.settings());
        return "payroll/reports";
    }

    // ----- Settings -----

    @GetMapping("/settings")
    public String settings(@RequestParam(defaultValue = "general") String tab, Model model) {
        model.addAttribute("tab", tab);
        model.addAttribute("settings", payrollService.settings());
        if (payeBandRepository.count() == 0) {
            payrollService.resetPayeBandsToDefault();
        }
        model.addAttribute("bands", payeBandRepository.findAllByOrderByMinAmount());
        model.addAttribute("nssf", payrollService.nssf());
        model.addAttribute("shif", payrollService.shif());
        model.addAttribute("levy", payrollService.housingLevy());
        model.addAttribute("pension", payrollService.pension());
        return "payroll/settings";
    }

    @PostMapping("/settings/general")
    public String saveGeneral(@RequestParam String payslipPrefix,
                              @RequestParam(required = false) String kraPin,
                              @RequestParam(required = false) String nssfEmployerNo,
                              @RequestParam(required = false) String shifEmployerNo,
                              @RequestParam(required = false) String address,
                              @RequestParam(defaultValue = "false") boolean autoApprove,
                              RedirectAttributes redirect) {
        PayrollSettings settings = payrollService.settings();
        settings.setPayslipPrefix(payslipPrefix.trim().toUpperCase());
        settings.setKraPin(kraPin);
        settings.setNssfEmployerNo(nssfEmployerNo);
        settings.setShifEmployerNo(shifEmployerNo);
        settings.setAddress(address);
        settings.setAutoApprove(autoApprove);
        redirect.addFlashAttribute("toast", "General settings saved");
        return "redirect:/payroll/settings";
    }

    @PostMapping("/settings/paye")
    public String addPayeBand(@RequestParam BigDecimal minAmount,
                              @RequestParam(required = false) BigDecimal maxAmount,
                              @RequestParam BigDecimal rate, RedirectAttributes redirect) {
        PayeBand band = new PayeBand();
        band.setMinAmount(minAmount);
        band.setMaxAmount(maxAmount);
        band.setRate(rate);
        payeBandRepository.save(band);
        redirect.addFlashAttribute("toast", "Tax bracket added");
        return "redirect:/payroll/settings?tab=paye";
    }

    @PostMapping("/settings/paye/{id}/delete")
    public String deletePayeBand(@PathVariable Long id, RedirectAttributes redirect) {
        payeBandRepository.deleteById(id);
        redirect.addFlashAttribute("toast", "Tax bracket removed");
        return "redirect:/payroll/settings?tab=paye";
    }

    @PostMapping("/settings/paye/reset")
    public String resetPaye(RedirectAttributes redirect) {
        payrollService.resetPayeBandsToDefault();
        redirect.addFlashAttribute("toast", "PAYE brackets reset to current KRA bands");
        return "redirect:/payroll/settings?tab=paye";
    }

    @PostMapping("/settings/nssf")
    public String saveNssf(@RequestParam BigDecimal rate, @RequestParam BigDecimal lowerLimit,
                           @RequestParam BigDecimal upperLimit, RedirectAttributes redirect) {
        StatutorySettings.Nssf nssf = payrollService.nssf();
        nssf.setRate(rate);
        nssf.setLowerLimit(lowerLimit);
        nssf.setUpperLimit(upperLimit);
        redirect.addFlashAttribute("toast", "NSSF settings saved");
        return "redirect:/payroll/settings?tab=nssf";
    }

    @PostMapping("/settings/shif")
    public String saveShif(@RequestParam BigDecimal rate, @RequestParam BigDecimal minAmount,
                           RedirectAttributes redirect) {
        StatutorySettings.Shif shif = payrollService.shif();
        shif.setRate(rate);
        shif.setMinAmount(minAmount);
        redirect.addFlashAttribute("toast", "SHIF settings saved");
        return "redirect:/payroll/settings?tab=shif";
    }

    @PostMapping("/settings/housing-levy")
    public String saveLevy(@RequestParam BigDecimal employeeRate, @RequestParam BigDecimal employerRate,
                           RedirectAttributes redirect) {
        StatutorySettings.HousingLevy levy = payrollService.housingLevy();
        levy.setEmployeeRate(employeeRate);
        levy.setEmployerRate(employerRate);
        redirect.addFlashAttribute("toast", "Housing Levy settings saved");
        return "redirect:/payroll/settings?tab=housing-levy";
    }

    @PostMapping("/settings/pension")
    public String savePension(@RequestParam BigDecimal defaultRate, @RequestParam BigDecimal maxDeductible,
                              @RequestParam(required = false) String fundName, RedirectAttributes redirect) {
        StatutorySettings.Pension pension = payrollService.pension();
        pension.setDefaultRate(defaultRate);
        pension.setMaxDeductible(maxDeductible);
        pension.setFundName(fundName);
        redirect.addFlashAttribute("toast", "Pension settings saved");
        return "redirect:/payroll/settings?tab=pension";
    }
}
