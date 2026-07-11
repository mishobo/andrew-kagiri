package com.school.service.payroll;

import com.school.service.payroll.KenyaPayrollService.Input;
import com.school.service.payroll.KenyaPayrollService.PayeBandRate;
import com.school.service.payroll.KenyaPayrollService.Rates;
import com.school.service.payroll.KenyaPayrollService.Result;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Hand-computed expectations against current Kenya statutory rates:
 * PAYE bands per Finance Act 2023, NSSF Act 2013 (2025 limits), SHIF 2.75%
 * (min 300), Housing Levy 1.5%, personal relief 2,400/month.
 */
class KenyaPayrollServiceTest {

    private final KenyaPayrollService service = new KenyaPayrollService();

    private Rates kenyaRates() {
        return new Rates(
                List.of(new PayeBandRate(bd(0), bd(24000), bd(10)),
                        new PayeBandRate(bd(24001), bd(32333), bd(25)),
                        new PayeBandRate(bd(32334), bd(500000), bd(30)),
                        new PayeBandRate(bd(500001), bd(800000), bd(32.5)),
                        new PayeBandRate(bd(800001), null, bd(35))),
                bd(6), bd(72000),
                bd(2.75), bd(300),
                bd(1.5),
                bd(30000),
                bd(2400),
                bd(15), bd(5000));
    }

    private static BigDecimal bd(double value) {
        return BigDecimal.valueOf(value);
    }

    private Input simpleInput(double basic) {
        return new Input(bd(basic), BigDecimal.ZERO, BigDecimal.ZERO,
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
    }

    @Test
    void midIncomeEarnerFullStatutoryStack() {
        Result result = service.compute(simpleInput(50000), kenyaRates());

        assertThat(result.gross()).isEqualByComparingTo("50000.00");
        assertThat(result.nssf()).isEqualByComparingTo("3000.00");          // 6% of 50,000
        assertThat(result.shif()).isEqualByComparingTo("1375.00");          // 2.75% of 50,000
        assertThat(result.housingLevy()).isEqualByComparingTo("750.00");    // 1.5% of 50,000
        assertThat(result.taxablePay()).isEqualByComparingTo("44875.00");
        // 2400 + 2083.25 + (44875-32333)*30% = 8245.85 − 2400 relief
        assertThat(result.paye()).isEqualByComparingTo("5845.85");
        assertThat(result.net()).isEqualByComparingTo("39029.15");
    }

    @Test
    void lowIncomeEarnerPaysNoPayeAfterRelief() {
        Result result = service.compute(simpleInput(20000), kenyaRates());

        assertThat(result.nssf()).isEqualByComparingTo("1200.00");
        assertThat(result.shif()).isEqualByComparingTo("550.00");
        assertThat(result.housingLevy()).isEqualByComparingTo("300.00");
        assertThat(result.taxablePay()).isEqualByComparingTo("17950.00");
        assertThat(result.paye()).isEqualByComparingTo("0.00");             // 1,795 tax < 2,400 relief
        assertThat(result.net()).isEqualByComparingTo("17950.00");
    }

    @Test
    void nssfIsCappedAtUpperEarningsLimit() {
        Result result = service.compute(simpleInput(100000), kenyaRates());

        assertThat(result.nssf()).isEqualByComparingTo("4320.00");          // 6% of 72,000 cap
        assertThat(result.shif()).isEqualByComparingTo("2750.00");
        assertThat(result.housingLevy()).isEqualByComparingTo("1500.00");
        assertThat(result.taxablePay()).isEqualByComparingTo("91430.00");
        // 2400 + 2083.25 + (91430-32333)*30% = 22212.35 − 2400
        assertThat(result.paye()).isEqualByComparingTo("19812.35");
    }

    @Test
    void shifHasMinimumContribution() {
        Result result = service.compute(simpleInput(8000), kenyaRates());
        assertThat(result.shif()).isEqualByComparingTo("300.00");           // 2.75% = 220 < min 300
    }

    @Test
    void pensionIsCappedAtThirtyThousand() {
        Input input = new Input(bd(400000), BigDecimal.ZERO, BigDecimal.ZERO,
                bd(10), BigDecimal.ZERO, BigDecimal.ZERO);                  // 10% of 400k = 40k > cap
        Result result = service.compute(input, kenyaRates());
        assertThat(result.pension()).isEqualByComparingTo("30000.00");
    }

    @Test
    void insuranceReliefReducesPayeUpToCap() {
        Input withPremium = new Input(bd(50000), BigDecimal.ZERO, BigDecimal.ZERO,
                BigDecimal.ZERO, bd(10000), BigDecimal.ZERO);               // relief = 1,500
        Result result = service.compute(withPremium, kenyaRates());
        assertThat(result.paye()).isEqualByComparingTo("4345.85");          // 5845.85 − 1500

        Input largePremium = new Input(bd(50000), BigDecimal.ZERO, BigDecimal.ZERO,
                BigDecimal.ZERO, bd(60000), BigDecimal.ZERO);               // 15% = 9,000 → capped 5,000
        assertThat(service.compute(largePremium, kenyaRates()).paye())
                .isEqualByComparingTo("845.85");
    }

    @Test
    void nonTaxableAllowancesIncreaseGrossButNotTaxablePay() {
        Input input = new Input(bd(50000), BigDecimal.ZERO, bd(10000),
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
        Result result = service.compute(input, kenyaRates());

        assertThat(result.gross()).isEqualByComparingTo("60000.00");
        // statutory deductions rise with gross but taxable base excludes the non-taxable allowance
        assertThat(result.nssf()).isEqualByComparingTo("3600.00");
        assertThat(result.taxablePay()).isEqualByComparingTo("43850.00");   // 50000−3600−1650−900−0
    }

    @Test
    void highIncomeHitsTopBands() {
        Result result = service.compute(simpleInput(900000), kenyaRates());
        // NSSF 4320, SHIF 24750, AHL 13500 → taxable 857,430
        assertThat(result.taxablePay()).isEqualByComparingTo("857430.00");
        // 2400 + 2083.25 + 140300.10 (to 500k) + 97500 (32.5% band) + 20100.50 (35% above 800k)
        // = 262383.85 − 2400 = 259983.85
        assertThat(result.paye()).isEqualByComparingTo("259983.85");
    }

    @Test
    void otherDeductionsReduceNetOnly() {
        Input input = new Input(bd(50000), BigDecimal.ZERO, BigDecimal.ZERO,
                BigDecimal.ZERO, BigDecimal.ZERO, bd(2000));                // e.g. SACCO loan
        Result result = service.compute(input, kenyaRates());
        assertThat(result.paye()).isEqualByComparingTo("5845.85");
        assertThat(result.net()).isEqualByComparingTo("37029.15");
    }
}
