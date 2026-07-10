package com.example.merchantgateway.domain

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Instant

enum class MerchantStatus {
    PENDING_REVIEW,
    APPROVED,
    REJECTED
}

@Entity
@Table(name = "merchants")
class Merchant(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null,

    @Column(nullable = false)
    var name: String = "",

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    var status: MerchantStatus = MerchantStatus.PENDING_REVIEW,

    /** Maximum amount (EUR) this merchant may authorize per transaction. */
    @Column(nullable = false)
    var transactionLimit: Double = 1000.0,

    @Column(nullable = false)
    var createdAt: Instant = Instant.now()
)

@Entity
@Table(name = "payment_authorizations")
class PaymentAuthorization(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null,

    @Column(nullable = false)
    var merchantId: Long = 0,

    /** Total basket amount in EUR. */
    @Column(nullable = false)
    var amount: Double = 0.0,

    @Column(nullable = false)
    var idempotencyKey: String = "",

    @Column(nullable = false)
    var createdAt: Instant = Instant.now()
)
