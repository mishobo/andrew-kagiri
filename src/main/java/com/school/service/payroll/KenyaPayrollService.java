package com.school.service.payroll;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * Kenya statutory payroll engine. All rates are supplied by the caller (read
 * from per-school DB tables at run time) so KRA circular changes never require
 * a code change.
 *
 * Computation order (post Tax Laws Amendment Act 2024):
 *  1. Gross = basic + all allowances.
 *  2. NSSF = rate × min(gross, upper limit)  — Tier I + II combined.
 *  3. SHIF = max(rate × gross, minimum contribution).
 *  4. Housing Levy = employee rate × gross.
 *  5. Pension = min(pension rate × basic, monthly deductible cap, KES 30,000 default).
 *  6. Taxable pay = basic + taxable allowances − NSSF − SHIF − Housing Levy − pension.
 *  7. PAYE = banded tax on taxable pay − personal relief − insurance relief
 *     (rate × premiums, capped), floored at zero.
 *  8. Net = gross − NSSF − SHIF − Housing Levy − pension − PAYE − other deductions.
 */
public class KenyaPayrollService {

    public record PayeBandRate(BigDecimal min, BigDecimal max, BigDecimal ratePercent) {}

    public record Rates(List<PayeBandRate> payeBands,
                        BigDecimal nssfRatePercent, BigDecimal nssfUpperLimit,
                        BigDecimal shifRatePercent, BigDecimal shifMinimum,
                        BigDecimal housingLevyRatePercent,
                        BigDecimal pensionCap,
                        BigDecimal personalRelief,
                        BigDecimal insuranceReliefRatePercent, BigDecimal insuranceReliefCap) {}

    public record Input(BigDecimal basic, BigDecimal taxableAllowances, BigDecimal nonTaxableAllowances,
                        BigDecimal pensionRatePercent, BigDecimal insurancePremium,
                        BigDecimal otherDeductions) {}

    public record Result(BigDecimal gross, BigDecimal nssf, BigDecimal shif, BigDecimal housingLevy,
                         BigDecimal pension, BigDecimal taxablePay, BigDecimal paye, BigDecimal net) {}

    public Result compute(Input input, Rates rates) {
        BigDecimal basic = nz(input.basic());
        BigDecimal taxableAllowances = nz(input.taxableAllowances());
        BigDecimal nonTaxableAllowances = nz(input.nonTaxableAllowances());
        BigDecimal gross = basic.add(taxableAllowances).add(nonTaxableAllowances);

        BigDecimal nssf = percent(rates.nssfRatePercent(), gross.min(rates.nssfUpperLimit()));
        BigDecimal shif = percent(rates.shifRatePercent(), gross).max(rates.shifMinimum());
        BigDecimal housingLevy = percent(rates.housingLevyRatePercent(), gross);
        BigDecimal pension = percent(nz(input.pensionRatePercent()), basic).min(rates.pensionCap());

        BigDecimal taxablePay = basic.add(taxableAllowances)
                .subtract(nssf).subtract(shif).subtract(housingLevy).subtract(pension)
                .max(BigDecimal.ZERO);

        BigDecimal grossTax = bandedTax(taxablePay, rates.payeBands());
        BigDecimal insuranceRelief = percent(rates.insuranceReliefRatePercent(), nz(input.insurancePremium()))
                .min(rates.insuranceReliefCap());
        BigDecimal paye = grossTax.subtract(rates.personalRelief()).subtract(insuranceRelief)
                .max(BigDecimal.ZERO)
                .setScale(2, RoundingMode.HALF_UP);

        BigDecimal net = gross.subtract(nssf).subtract(shif).subtract(housingLevy)
                .subtract(pension).subtract(paye).subtract(nz(input.otherDeductions()))
                .setScale(2, RoundingMode.HALF_UP);

        return new Result(scale(gross), scale(nssf), scale(shif), scale(housingLevy),
                scale(pension), scale(taxablePay), paye, net);
    }

    /**
     * Progressive tax across the monthly income bands. Bands are stored KRA
     * style (0–24,000 / 24,001–32,333 / …), so each band's lower threshold is
     * min − 1 except the first.
     */
    BigDecimal bandedTax(BigDecimal taxablePay, List<PayeBandRate> bands) {
        BigDecimal tax = BigDecimal.ZERO;
        for (PayeBandRate band : bands) {
            BigDecimal lower = band.min().signum() == 0 ? BigDecimal.ZERO
                    : band.min().subtract(BigDecimal.ONE);
            if (taxablePay.compareTo(lower) <= 0) {
                break;
            }
            BigDecimal upper = band.max() != null ? band.max().min(taxablePay) : taxablePay;
            tax = tax.add(percent(band.ratePercent(), upper.subtract(lower)));
        }
        return tax;
    }

    private static BigDecimal percent(BigDecimal ratePercent, BigDecimal amount) {
        return amount.multiply(ratePercent).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
    }

    private static BigDecimal nz(BigDecimal value) {
        return value != null ? value : BigDecimal.ZERO;
    }

    private static BigDecimal scale(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP);
    }
}
