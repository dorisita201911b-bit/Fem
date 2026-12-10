package com.fem.common.finance;

import com.fem.common.finance.AmortizacionUtil.CuotaPlanDTO;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AmortizacionUtilTest {

    @Test
    void debeCalcularCuotaFijaYCerrarSaldoEnCero() {
        BigDecimal monto = new BigDecimal("4500000.00");
        BigDecimal tasa = new BigDecimal("0.90");
        int plazo = 18;

        BigDecimal cuota = AmortizacionUtil.calcularCuotaMensual(monto, tasa, plazo);
        assertTrue(cuota.compareTo(new BigDecimal("270000")) > 0);
        assertTrue(cuota.compareTo(new BigDecimal("275000")) < 0);

        List<CuotaPlanDTO> plan = AmortizacionUtil.generarPlanPagos(monto, tasa, plazo);
        assertEquals(plazo, plan.size());
        assertEquals(0, plan.get(plan.size() - 1).saldo().compareTo(BigDecimal.ZERO));

        BigDecimal totalCapital = plan.stream()
                .map(CuotaPlanDTO::abonoCapital)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        assertEquals(0, totalCapital.compareTo(monto));
    }
}
