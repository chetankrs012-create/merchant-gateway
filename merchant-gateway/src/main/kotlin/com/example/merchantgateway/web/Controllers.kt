package com.example.merchantgateway.web

import com.example.merchantgateway.domain.Merchant
import com.example.merchantgateway.domain.PaymentAuthorization
import com.example.merchantgateway.service.AuthorizationDeclinedException
import com.example.merchantgateway.service.AuthorizationResult
import com.example.merchantgateway.service.MerchantService
import com.example.merchantgateway.service.PaymentService
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestHeader
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.bind.annotation.RestControllerAdvice

data class CreateMerchantRequest(val name: String, val transactionLimit: Double = 1000.0)
data class AuthorizeRequest(val merchantId: Long, val amount: Double)
data class ErrorResponse(val error: String)

@RestController
@RequestMapping("/merchants")
class MerchantController(private val merchantService: MerchantService) {

    @PostMapping
    fun create(@RequestBody request: CreateMerchantRequest): Merchant =
        merchantService.create(request.name, request.transactionLimit)

    @PostMapping("/{id}/approve")
    fun approve(@PathVariable id: Long): Merchant = merchantService.approve(id)

    @PostMapping("/{id}/reject")
    fun reject(@PathVariable id: Long): Merchant = merchantService.reject(id)

    @GetMapping("/{id}")
    fun get(@PathVariable id: Long): Merchant = merchantService.get(id)
}

@RestController
@RequestMapping("/payments")
class PaymentController(private val paymentService: PaymentService) {

    @PostMapping("/authorize")
    fun authorize(
        @RequestHeader("Idempotency-Key") idempotencyKey: String,
        @RequestBody request: AuthorizeRequest
    ): AuthorizationResult =
        paymentService.authorize(idempotencyKey, request.merchantId, request.amount)

    @GetMapping
    fun list(): List<PaymentAuthorization> = paymentService.list()
}

@RestControllerAdvice
class ApiExceptionHandler {

    @ExceptionHandler(AuthorizationDeclinedException::class)
    fun declined(e: AuthorizationDeclinedException): ResponseEntity<ErrorResponse> =
        ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY).body(ErrorResponse(e.message ?: "declined"))

    @ExceptionHandler(NoSuchElementException::class)
    fun notFound(e: NoSuchElementException): ResponseEntity<ErrorResponse> =
        ResponseEntity.status(HttpStatus.NOT_FOUND).body(ErrorResponse(e.message ?: "not found"))
}
