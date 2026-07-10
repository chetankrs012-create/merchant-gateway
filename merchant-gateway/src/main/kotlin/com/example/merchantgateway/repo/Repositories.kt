package com.example.merchantgateway.repo

import com.example.merchantgateway.domain.Merchant
import com.example.merchantgateway.domain.PaymentAuthorization
import org.springframework.data.jpa.repository.JpaRepository

interface MerchantRepository : JpaRepository<Merchant, Long>

interface PaymentAuthorizationRepository : JpaRepository<PaymentAuthorization, Long> {
    fun findFirstByIdempotencyKey(idempotencyKey: String): PaymentAuthorization?
    fun countByIdempotencyKey(idempotencyKey: String): Long
}
