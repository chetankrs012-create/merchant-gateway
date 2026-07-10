package com.example.merchantgateway.service

import com.example.merchantgateway.domain.MerchantStatus
import com.example.merchantgateway.domain.PaymentAuthorization
import com.example.merchantgateway.repo.MerchantRepository
import com.example.merchantgateway.repo.PaymentAuthorizationRepository
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

class AuthorizationDeclinedException(message: String) : RuntimeException(message)

data class AuthorizationResult(
    val authorizationId: Long,
    val merchantId: Long,
    val amount: Double,
    val installments: List<Double>,
    val replayed: Boolean
)

@Service
class PaymentService(
    private val merchantRepository: MerchantRepository,
    private val paymentAuthorizationRepository: PaymentAuthorizationRepository,
    private val installmentCalculator: InstallmentCalculator
) {
    private val log = LoggerFactory.getLogger(javaClass)

    /**
     * Authorizes a "Pay in 3" payment for a merchant.
     *
     * Idempotency: partners retry on timeouts, so the same Idempotency-Key
     * must never produce two authorizations. If we have seen the key before,
     * we return the original authorization instead of creating a new one.
     */
    @Transactional
    fun authorize(idempotencyKey: String, merchantId: Long, amount: Double): AuthorizationResult {
        val existing = paymentAuthorizationRepository.findFirstByIdempotencyKey(idempotencyKey)
        if (existing != null) {
            log.debug("Replaying authorization {} for idempotency key {}", existing.id, idempotencyKey)
            return existing.toResult(replayed = true)
        }

        val merchant = merchantRepository.findById(merchantId)
            .orElseThrow { NoSuchElementException("merchant $merchantId not found") }

        if (merchant.status == MerchantStatus.REJECTED) {
            throw AuthorizationDeclinedException("merchant $merchantId is not allowed to transact")
        }

        if (amount > merchant.transactionLimit) {
            throw AuthorizationDeclinedException(
                "amount $amount exceeds merchant limit ${merchant.transactionLimit}"
            )
        }

        val authorization = paymentAuthorizationRepository.save(
            PaymentAuthorization(
                merchantId = merchantId,
                amount = amount,
                idempotencyKey = idempotencyKey
            )
        )
        log.info("Created authorization {} for merchant {} amount {}", authorization.id, merchantId, amount)
        return authorization.toResult(replayed = false)
    }

    fun list(): List<PaymentAuthorization> = paymentAuthorizationRepository.findAll()

    private fun PaymentAuthorization.toResult(replayed: Boolean) = AuthorizationResult(
        authorizationId = id ?: error("authorization has no id"),
        merchantId = merchantId,
        amount = amount,
        installments = installmentCalculator.split(amount),
        replayed = replayed
    )
}
