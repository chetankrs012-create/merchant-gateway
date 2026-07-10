package com.example.merchantgateway.service

import com.example.merchantgateway.domain.Merchant
import com.example.merchantgateway.domain.MerchantStatus
import com.example.merchantgateway.repo.MerchantRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class MerchantService(
    private val merchantRepository: MerchantRepository
) {

    @Transactional
    fun create(name: String, transactionLimit: Double): Merchant {
        val merchant = Merchant(name = name, transactionLimit = transactionLimit)
        return merchantRepository.save(merchant)
    }

    @Transactional
    fun approve(id: Long): Merchant {
        val merchant = merchantRepository.findById(id)
            .orElseThrow { NoSuchElementException("merchant $id not found") }
        merchant.status = MerchantStatus.APPROVED
        return merchantRepository.save(merchant)
    }

    @Transactional
    fun reject(id: Long): Merchant {
        val merchant = merchantRepository.findById(id)
            .orElseThrow { NoSuchElementException("merchant $id not found") }
        merchant.status = MerchantStatus.REJECTED
        return merchantRepository.save(merchant)
    }

    fun get(id: Long): Merchant =
        merchantRepository.findById(id)
            .orElseThrow { NoSuchElementException("merchant $id not found") }
}
