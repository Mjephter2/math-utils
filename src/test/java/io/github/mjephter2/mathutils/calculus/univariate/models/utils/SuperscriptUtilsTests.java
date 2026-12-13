package io.github.mjephter2.mathutils.calculus.univariate.models.utils;

import org.junit.jupiter.api.Test;
import io.github.mjephter2.mathutils.calculus.univariate.utils.SuperscriptUtil;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class SuperscriptUtilsTests {

    @Test
    public void convertToSuperscriptTest() {
        assertEquals("¹²³", SuperscriptUtil.convertToSuperscript(123));
        assertEquals("¹²³⁴⁵⁶⁷⁸⁹", SuperscriptUtil.convertToSuperscript(123456789));
    }

    @Test
    public void convertDoubleToSuperscriptTest() {
        assertEquals("¹²³˙⁴⁵⁶⁷⁸⁹", SuperscriptUtil.convertToSuperscript(123.456789));
    }
}
