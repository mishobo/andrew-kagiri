package com.school.service.payroll;

import com.school.config.TenantContext;
import com.school.domain.payroll.PayTypes;
import com.school.domain.payroll.PayrollRun;
import com.school.domain.payroll.PayrollSettings;
import com.school.domain.payroll.Payslip;
import com.school.domain.payroll.StaffPayProfile;
import com.school.domain.payroll.StatutorySettings;
import com.school.domain.staff.Staff;
import com.school.repository.payroll.HousingLevyRepository;
import com.school.repository.payroll.NssfRepository;
import com.school.repository.payroll.PayeBandRepository;
import com.school.repository.payroll.PayrollRunRepository;
import com.school.repository.payroll.PayrollSettingsRepository;
import com.school.repository.payroll.PayslipRepository;
import com.school.repository.payroll.PensionRepository;
import com.school.repository.payroll.ShifRepository;
import com.school.repository.payroll.StaffAllowanceRepository;
import com.school.repository.payroll.StaffDeductionRepository;
import com.school.repository.payroll.StaffPayProfileRepository;
import com.school.repository.core.SchoolRepository;
import com.school.repository.staff.StaffRepository;
import com.school.util.PdfGenerator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class PayrollService {

    public record PreviewRow(Staff staff, KenyaPayrollService.Result result) {}

    public record Preview(List<PreviewRow> rows, BigDecimal totalGross, BigDecimal totalDeductions,
                          BigDecimal totalNet) {}

    private final KenyaPayrollService engine = new KenyaPayrollService();

    private final PayrollSettingsRepository settingsRepository;
    private final PayeBandRepository payeBandRepository;
    private final NssfRepository nssfRepository;
    private final ShifRepository shifRepository;
    private final HousingLevyRepository housingLevyRepository;
    private final PensionRepository pensionRepository;
    private final StaffAllowanceRepository staffAllowanceRepository;
    private final StaffDeductionRepository staffDeductionRepository;
    private final StaffPayProfileRepository payProfileRepository;
    private final PayrollRunRepository runRepository;
    private final PayslipRepository payslipRepository;
    private final StaffRepository staffRepository;
    private final SchoolRepository schoolRepository;
    private final PdfGenerator pdfGenerator;

    public PayrollService(PayrollSettingsRepository settingsRepository, PayeBandRepository payeBandRepository,
                          NssfRepository nssfRepository, ShifRepository shifRepository,
                          HousingLevyRepository housingLevyRepository, PensionRepository pensionRepository,
                          StaffAllowanceRepository staffAllowanceRepository,
                          StaffDeductionRepository staffDeductionRepository,
                          StaffPayProfileRepository payProfileRepository, PayrollRunRepository runRepository,
                          PayslipRepository payslipRepository, StaffRepository staffRepository,
                          SchoolRepository schoolRepository, PdfGenerator pdfGenerator) {
        this.settingsRepository = settingsRepository;
        this.payeBandRepository = payeBandRepository;
        this.nssfRepository = nssfRepository;
        this.shifRepository = shifRepository;
        this.housingLevyRepository = housingLevyRepository;
        this.pensionRepository = pensionRepository;
        this.staffAllowanceRepository = staffAllowanceRepository;
        this.staffDeductionRepository = staffDeductionRepository;
        this.payProfileRepository = payProfileRepository;
        this.runRepository = runRepository;
        this.payslipRepository = payslipRepository;
        this.staffRepository = staffRepository;
        this.schoolRepository = schoolRepository;
        this.pdfGenerator = pdfGenerator;
    }

    // ----- settings access (create defaults on first touch) -----

    @Transactional
    public PayrollSettings settings() {
        return settingsRepository.findFirstByOrderById()
                .orElseGet(() -> settingsRepository.save(new PayrollSettings()));
    }

    @Transactional
    public StatutorySettings.Nssf nssf() {
        return nssfRepository.findFirstByOrderById()
                .orElseGet(() -> nssfRepository.save(new StatutorySettings.Nssf()));
    }

    @Transactional
    public StatutorySettings.Shif shif() {
        return shifRepository.findFirstByOrderById()
                .orElseGet(() -> shifRepository.save(new StatutorySettings.Shif()));
    }

    @Transactional
    public StatutorySettings.HousingLevy housingLevy() {
        return housingLevyRepository.findFirstByOrderById()
                .orElseGet(() -> housingLevyRepository.save(new StatutorySettings.HousingLevy()));
    }

    @Transactional
    public StatutorySettings.Pension pension() {
        return pensionRepository.findFirstByOrderById()
                .orElseGet(() -> pensionRepository.save(new StatutorySettings.Pension()));
    }

    /** Current KRA monthly bands (Finance Act 2023). */
    @Transactional
    public void resetPayeBandsToDefault() {
        payeBandRepository.deleteAll();
        record Band(double min, Double max, double rate) {}
        for (Band band : List.of(new Band(0, 24000d, 10), new Band(24001, 32333d, 25),
                new Band(32334, 500000d, 30), new Band(500001, 800000d, 32.5),
                new Band(800001, null, 35))) {
            com.school.domain.payroll.PayeBand entity = new com.school.domain.payroll.PayeBand();
            entity.setMinAmount(BigDecimal.valueOf(band.min()));
            entity.setMaxAmount(band.max() != null ? BigDecimal.valueOf(band.max()) : null);
            entity.setRate(BigDecimal.valueOf(band.rate()));
            payeBandRepository.save(entity);
        }
    }

    @Transactional
    public KenyaPayrollService.Rates currentRates() {
        if (payeBandRepository.count() == 0) {
            resetPayeBandsToDefault();
        }
        List<KenyaPayrollService.PayeBandRate> bands = payeBandRepository.findAllByOrderByMinAmount().stream()
                .map(b -> new KenyaPayrollService.PayeBandRate(b.getMinAmount(), b.getMaxAmount(), b.getRate()))
                .toList();
        PayrollSettings settings = settings();
        StatutorySettings.Nssf nssf = nssf();
        StatutorySettings.Shif shif = shif();
        StatutorySettings.HousingLevy levy = housingLevy();
        StatutorySettings.Pension pension = pension();
        return new KenyaPayrollService.Rates(bands,
                nssf.getRate(), nssf.getUpperLimit(),
                shif.getRate(), shif.getMinAmount(),
                levy.getEmployeeRate(),
                pension.getMaxDeductible(),
                settings.getPersonalRelief(),
                settings.getInsuranceReliefRate(), settings.getInsuranceReliefCap());
    }

    // ----- computation -----

    @Transactional
    public KenyaPayrollService.Result computeFor(Staff staff, KenyaPayrollService.Rates rates) {
        StaffPayProfile profile = payProfileRepository.findByStaffId(staff.getId())
                .orElseGet(() -> {
                    StaffPayProfile created = new StaffPayProfile();
                    created.setStaff(staff);
                    return payProfileRepository.save(created);
                });
        BigDecimal taxableAllowances = BigDecimal.ZERO;
        BigDecimal nonTaxableAllowances = BigDecimal.ZERO;
        for (PayTypes.StaffAllowance allowance : staffAllowanceRepository.findByStaffId(staff.getId())) {
            if (allowance.getType().isTaxable()) {
                taxableAllowances = taxableAllowances.add(allowance.getAmount());
            } else {
                nonTaxableAllowances = nonTaxableAllowances.add(allowance.getAmount());
            }
        }
        BigDecimal otherDeductions = staffDeductionRepository.findByStaffId(staff.getId()).stream()
                .map(PayTypes.StaffDeduction::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return engine.compute(new KenyaPayrollService.Input(
                profile.getBasicSalary(), taxableAllowances, nonTaxableAllowances,
                profile.getPensionRate(), profile.getInsurancePremium(), otherDeductions), rates);
    }

    @Transactional
    public Preview preview(Set<Long> staffIds) {
        KenyaPayrollService.Rates rates = currentRates();
        List<PreviewRow> rows = new ArrayList<>();
        BigDecimal totalGross = BigDecimal.ZERO;
        BigDecimal totalNet = BigDecimal.ZERO;
        for (Staff staff : staffRepository.findByStatusOrderByName(Staff.Status.ACTIVE)) {
            if (staffIds != null && !staffIds.isEmpty() && !staffIds.contains(staff.getId())) {
                continue;
            }
            KenyaPayrollService.Result result = computeFor(staff, rates);
            rows.add(new PreviewRow(staff, result));
            totalGross = totalGross.add(result.gross());
            totalNet = totalNet.add(result.net());
        }
        return new Preview(rows, totalGross, totalGross.subtract(totalNet), totalNet);
    }

    @Transactional
    public PayrollRun generate(int month, int year, Set<Long> staffIds) {
        if (runRepository.findByMonthAndYear(month, year).isPresent()) {
            throw new IllegalStateException("A payroll run for this period already exists");
        }
        PayrollRun run = new PayrollRun();
        run.setMonth(month);
        run.setYear(year);
        if (settings().isAutoApprove()) {
            run.setStatus(PayrollRun.Status.APPROVED);
        }
        run = runRepository.save(run);

        KenyaPayrollService.Rates rates = currentRates();
        String prefix = settings().getPayslipPrefix();
        int sequence = 1;
        for (Staff staff : staffRepository.findByStatusOrderByName(Staff.Status.ACTIVE)) {
            if (staffIds != null && !staffIds.isEmpty() && !staffIds.contains(staff.getId())) {
                continue;
            }
            KenyaPayrollService.Result result = computeFor(staff, rates);
            StaffPayProfile profile = payProfileRepository.findByStaffId(staff.getId()).orElseThrow();
            Payslip payslip = new Payslip();
            payslip.setRun(run);
            payslip.setStaff(staff);
            payslip.setPayslipNo("%s-%d%02d-%03d".formatted(prefix, year, month, sequence++));
            payslip.setBasic(profile.getBasicSalary());
            payslip.setAllowances(result.gross().subtract(profile.getBasicSalary()));
            payslip.setGross(result.gross());
            payslip.setNssf(result.nssf());
            payslip.setShif(result.shif());
            payslip.setHousingLevy(result.housingLevy());
            payslip.setPension(result.pension());
            payslip.setTaxablePay(result.taxablePay());
            payslip.setPaye(result.paye());
            payslip.setOtherDeductions(result.gross().subtract(result.nssf()).subtract(result.shif())
                    .subtract(result.housingLevy()).subtract(result.pension())
                    .subtract(result.paye()).subtract(result.net()));
            payslip.setNet(result.net());
            payslipRepository.save(payslip);
        }
        return run;
    }

    @Transactional(readOnly = true)
    public byte[] payslipPdf(Long payslipId) {
        Payslip payslip = payslipRepository.findById(payslipId).orElseThrow();
        Map<String, Object> model = new HashMap<>();
        model.put("payslip", payslip);
        model.put("settings", settings());
        model.put("school", schoolRepository.findById(TenantContext.require()).orElseThrow());
        model.put("profile", payProfileRepository.findByStaffId(payslip.getStaff().getId()).orElse(null));
        return pdfGenerator.render("payroll/pdf/payslip", model);
    }
}
