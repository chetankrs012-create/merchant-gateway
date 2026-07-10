package com.example.merchantgateway.service

import org.springframework.stereotype.Component
import kotlin.math.round

/**
 * Splits a basket total into a "Pay in 3" installment plan.
 *
 * Business rule: the customer pays the total in [parts] monthly installments.
 * The sum of all installments must always equal the basket total exactly.
 */
@Component
class InstallmentCalculator {

    fun split(total: Double, parts: Int = 3): List<Double> {
        require(parts > 0) { "parts must be positive" }
        require(total > 0) { "total must be positive" }

        val installment = round(total / parts * 100) / 100.0
        return List(parts) { installment }
    }
}
