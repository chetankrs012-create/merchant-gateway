package com.example.merchantgateway

import com.example.merchantgateway.service.InstallmentCalculator
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

class InstallmentCalculatorTest {

    private val calculator = InstallmentCalculator()

    @Test
    fun `splits 90 into three equal installments`() {
        assertEquals(listOf(30.0, 30.0, 30.0), calculator.split(90.0, 3))
    }

    @Test
    fun `splits 300 into three equal installments`() {
        assertEquals(listOf(100.0, 100.0, 100.0), calculator.split(300.0, 3))
    }

    @Test
    fun `splits 60 into two equal installments`() {
        assertEquals(listOf(30.0, 30.0), calculator.split(60.0, 2))
    }
}
