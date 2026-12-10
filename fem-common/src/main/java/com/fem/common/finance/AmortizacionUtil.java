package com.fem.common.finance;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

/**
 * Utilidad financiera para el calculo de amortizacion bajo sistema frances (RN-03, RF-11).
 */
public final class AmortizacionUtil {

    private static final BigDecimal CIEN = new BigDecimal("100");

    private AmortizacionUtil() {
    }

    public record CuotaPlanDTO(
            int numeroCuota,
            BigDecimal valorCuota,
            BigDecimal abonoCapital,
            BigDecimal interes,
            BigDecimal saldo
    ) {
    }

    /**
     * Calcula la cuota fija mensual: cuota = monto * i / (1 - (1 + i)^(-n))
     */
    public static BigDecimal calcularCuotaMensual(BigDecimal monto, BigDecimal tasaMensualPorcentaje, int plazoMeses) {
        if (monto == null || monto.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("El monto del préstamo debe ser mayor a cero.");
        }
        if (plazoMeses <= 0) {
            throw new IllegalArgumentException("El plazo en meses debe ser mayor a cero.");
        }
        if (tasaMensualPorcentaje == null || tasaMensualPorcentaje.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("La tasa de interés no puede ser negativa.");
        }
        if (tasaMensualPorcentaje.compareTo(BigDecimal.ZERO) == 0) {
            return monto.divide(BigDecimal.valueOf(plazoMeses), 2, RoundingMode.HALF_UP);
        }

        BigDecimal i = tasaMensualPorcentaje.divide(CIEN, MathContext.DECIMAL128);
        BigDecimal factorPotencia = BigDecimal.ONE.add(i, MathContext.DECIMAL128).pow(plazoMeses, MathContext.DECIMAL128);
        BigDecimal inverso = BigDecimal.ONE.divide(factorPotencia, MathContext.DECIMAL128);
        BigDecimal denominador = BigDecimal.ONE.subtract(inverso, MathContext.DECIMAL128);
        return monto.multiply(i, MathContext.DECIMAL128).divide(denominador, 2, RoundingMode.HALF_UP);
    }

    /**
     * Genera la tabla de amortizacion mes a mes ajustando la ultima cuota para cerrar el saldo en 0.00.
     */
    public static List<CuotaPlanDTO> generarPlanPagos(BigDecimal monto, BigDecimal tasaMensualPorcentaje, int plazoMeses) {
        BigDecimal cuotaFija = calcularCuotaMensual(monto, tasaMensualPorcentaje, plazoMeses);
        BigDecimal i = tasaMensualPorcentaje.divide(CIEN, MathContext.DECIMAL128);
        BigDecimal saldo = monto.setScale(2, RoundingMode.HALF_UP);

        List<CuotaPlanDTO> plan = new ArrayList<>(plazoMeses);
        for (int mes = 1; mes <= plazoMeses; mes++) {
            BigDecimal interes = saldo.multiply(i, MathContext.DECIMAL128).setScale(2, RoundingMode.HALF_UP);
            BigDecimal abonoCapital;
            BigDecimal valorCuota;

            if (mes == plazoMeses) {
                abonoCapital = saldo;
                valorCuota = abonoCapital.add(interes).setScale(2, RoundingMode.HALF_UP);
                saldo = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
            } else {
                abonoCapital = cuotaFija.subtract(interes).setScale(2, RoundingMode.HALF_UP);
                valorCuota = cuotaFija;
                saldo = saldo.subtract(abonoCapital).setScale(2, RoundingMode.HALF_UP);
            }

            plan.add(new CuotaPlanDTO(mes, valorCuota, abonoCapital, interes, saldo));
        }
        return plan;
    }
}
