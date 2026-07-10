package com.example.merchantgateway

import com.example.merchantgateway.domain.PaymentAuthorization
import com.example.merchantgateway.repo.PaymentAuthorizationRepository
import com.example.merchantgateway.service.AuthorizationDeclinedException
import com.example.merchantgateway.service.InstallmentCalculator
import com.example.merchantgateway.service.MerchantService
import com.example.merchantgateway.service.PaymentService
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.dao.DataIntegrityViolationException
import java.math.BigDecimal
import java.util.UUID
import java.util.concurrent.Callable
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

@SpringBootTest
class TicketRegressionTest {

    @Autowired
    lateinit var merchantService: MerchantService

    @Autowired
    lateinit var paymentService: PaymentService

    @Autowired
    lateinit var paymentAuthorizationRepository: PaymentAuthorizationRepository

    @Test
    fun `#4711 installments for 89_99 split in 3 parts must sum to exactly 89_99`() {
        val installments = InstallmentCalculator().split(89.99, 3)
        val sum = installments
            .map { BigDecimal.valueOf(it) }
            .fold(BigDecimal.ZERO) { acc, installment -> acc + installment }

        assertEquals(
            BigDecimal("89.99"),
            sum,
            "Installments $installments sum to $sum but must equal 89.99 exactly"
        )
    }

    @Test
    fun `#4718 PENDING_REVIEW merchant must be declined when attempting to authorize`() {
        val merchant = merchantService.create(
            name = "Pending Corp #4718-${UUID.randomUUID()}",
            transactionLimit = 1000.0
        )

        assertFailsWith<AuthorizationDeclinedException> {
            paymentService.authorize(
                idempotencyKey = "key-4718-${merchant.id}",
                merchantId = merchant.id!!,
                amount = 99.00
            )
        }
    }

    @Test
    fun `#4723 same idempotency key is unique and concurrent retries replay one authorization`() {
        val merchant = merchantService.create(
            name = "Concurrent GmbH #4723-${UUID.randomUUID()}",
            transactionLimit = 5000.0
        )
        merchantService.approve(merchant.id!!)

        val duplicateKey = "idem-schema-4723-${UUID.randomUUID()}"
        paymentAuthorizationRepository.saveAndFlush(
            PaymentAuthorization(
                merchantId = merchant.id!!,
                amount = 45.50,
                idempotencyKey = duplicateKey
            )
        )

        assertFailsWith<DataIntegrityViolationException> {
            paymentAuthorizationRepository.saveAndFlush(
                PaymentAuthorization(
                    merchantId = merchant.id!!,
                    amount = 45.50,
                    idempotencyKey = duplicateKey
                )
            )
        }

        val threadCount = 64
        val pool = Executors.newFixedThreadPool(threadCount)

        try {
            repeat(3) { round ->
                val idempotencyKey = "idem-4723-r$round-${UUID.randomUUID()}"
                val readyLatch = CountDownLatch(threadCount)
                val startLatch = CountDownLatch(1)
                val tasks = (1..threadCount).map {
                    Callable {
                        readyLatch.countDown()
                        startLatch.await()
                        runCatching {
                            paymentService.authorize(idempotencyKey, merchant.id!!, 100.0)
                        }
                    }
                }

                val futures = tasks.map { pool.submit(it) }
                readyLatch.await()
                startLatch.countDown()
                val results = futures.map { it.get(10, TimeUnit.SECONDS) }
                val failures = results.mapNotNull { it.exceptionOrNull() }

                assertTrue(
                    failures.isEmpty(),
                    "Round $round: ${failures.size} concurrent calls failed instead of replaying; " +
                        "handle the duplicate-insert race by re-reading the committed authorization"
                )

                val distinctAuthorizationIds = results
                    .map { it.getOrThrow().authorizationId }
                    .distinct()

                assertEquals(
                    1,
                    distinctAuthorizationIds.size,
                    "Round $round: retries returned multiple authorization IDs: $distinctAuthorizationIds"
                )
                assertEquals(
                    1L,
                    paymentAuthorizationRepository.countByIdempotencyKey(idempotencyKey),
                    "Round $round: idempotency key $idempotencyKey created duplicate rows"
                )
            }
        } finally {
            pool.shutdownNow()
        }
    }
}
