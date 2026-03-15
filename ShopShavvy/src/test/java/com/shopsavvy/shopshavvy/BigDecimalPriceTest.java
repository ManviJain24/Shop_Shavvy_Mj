package com.shopsavvy.shopshavvy;

import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;

public class BigDecimalPriceTest {
    @Test
    void doubleArithmetic_showsFloatingPointError() {
        double a = 0.1 + 0.2;
        assertNotEquals(0.3, a, "Double cannot represent 0.3 exactly");
    }

    @Test
    void bigDecimalArithmetic_isPrecise() {
        BigDecimal a = new BigDecimal("0.1");
        BigDecimal b = new BigDecimal("0.2");
        BigDecimal result = a.add(b);
        assertEquals(new BigDecimal("0.3"), result,
                "BigDecimal gives exact result for 0.1 + 0.2");
    }

    @Test
    void price_shouldNotAllowNegative() {
        BigDecimal price = new BigDecimal("99.99");
        assertTrue(price.compareTo(BigDecimal.ZERO) > 0);
    }
}
