package com.example.shine.core.payment

import com.android.billingclient.api.AccountIdentifiers
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.Purchase
import com.example.shine.core.payment.mapper.toError
import com.example.shine.core.payment.mapper.toProductPurchaseOrNull
import com.example.shine.core.payment.mapper.toResult
import com.example.shine.core.payment.model.BillingError
import com.example.shine.core.payment.model.BillingException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`

class PlayBillingClientMapperTest {

    @Test
    fun `BillingResult OK maps to Result success`() {
        val billingResult = mockBillingResult(BillingClient.BillingResponseCode.OK)

        val result = billingResult.toResult()

        assertTrue(result.isSuccess)
    }

    @Test
    fun `BillingResult non-OK maps to Result failure with BillingException`() {
        val billingResult = mockBillingResult(
            code = BillingClient.BillingResponseCode.SERVICE_UNAVAILABLE,
            debugMessage = "Network down",
        )

        val result = billingResult.toResult()

        assertTrue(result.isFailure)
        val exception = result.exceptionOrNull() as BillingException
        assertEquals(BillingError.TransactionFailed, exception.error)
    }

    @Test
    fun `BillingResult maps response codes and PBL 9 sub-response codes to streamlined BillingError`() {
        assertEquals(
            BillingError.BillingUnavailable,
            mockBillingResult(BillingClient.BillingResponseCode.BILLING_UNAVAILABLE).toError(),
        )
        assertEquals(
            BillingError.BillingUnavailable,
            mockBillingResult(BillingClient.BillingResponseCode.FEATURE_NOT_SUPPORTED).toError(),
        )
        assertEquals(
            BillingError.ProductUnavailable,
            mockBillingResult(BillingClient.BillingResponseCode.ITEM_UNAVAILABLE).toError(),
        )
        assertEquals(
            BillingError.ProductUnavailable,
            mockBillingResult(
                code = BillingClient.BillingResponseCode.ERROR,
                subCode = BillingClient.OnPurchasesUpdatedSubResponseCode.USER_INELIGIBLE,
            ).toError(),
        )
        assertEquals(
            BillingError.TransactionFailed,
            mockBillingResult(
                code = BillingClient.BillingResponseCode.BILLING_UNAVAILABLE,
                subCode = BillingClient.OnPurchasesUpdatedSubResponseCode.PAYMENT_DECLINED_DUE_TO_INSUFFICIENT_FUNDS,
            ).toError(),
        )
        assertEquals(
            BillingError.TransactionFailed,
            mockBillingResult(BillingClient.BillingResponseCode.NETWORK_ERROR).toError(),
        )
    }

    @Test
    fun `Purchase maps purchased, pending, obfuscatedAccountId, and filters unspecified states`() {
        val purchased = mockPurchase(
            token = "tok_1",
            products = listOf("shine_pro"),
            acknowledged = true,
            state = Purchase.PurchaseState.PURCHASED,
            obfuscatedAccountId = "user_42",
        ).toProductPurchaseOrNull()!!

        assertEquals("tok_1", purchased.token)
        assertEquals(listOf("shine_pro"), purchased.productIds)
        assertEquals("shine_pro", purchased.primaryProductId)
        assertTrue(purchased.isAcknowledged)
        assertFalse(purchased.isPending)
        assertEquals("user_42", purchased.obfuscatedAccountId)
        assertTrue(purchased.belongsToUser("user_42"))
        assertFalse(purchased.belongsToUser("other_user"))

        val pending = mockPurchase(
            token = "tok_2",
            products = listOf("pack_small"),
            acknowledged = false,
            state = Purchase.PurchaseState.PENDING,
            obfuscatedAccountId = null,
        ).toProductPurchaseOrNull()!!

        assertFalse(pending.isAcknowledged)
        assertTrue(pending.isPending)
        assertFalse(pending.belongsToUser("any_user"))

        val unspecified = mockPurchase(
            token = "tok_3",
            products = listOf("pack_small"),
            acknowledged = false,
            state = Purchase.PurchaseState.UNSPECIFIED_STATE,
            obfuscatedAccountId = null,
        ).toProductPurchaseOrNull()

        assertNull(unspecified)
    }

    private fun mockBillingResult(
        code: Int,
        debugMessage: String = "",
        subCode: Int = BillingClient.OnPurchasesUpdatedSubResponseCode.NO_APPLICABLE_SUB_RESPONSE_CODE,
    ): BillingResult = mock(BillingResult::class.java).apply {
        `when`(responseCode).thenReturn(code)
        `when`(this.debugMessage).thenReturn(debugMessage)
        `when`(onPurchasesUpdatedSubResponseCode).thenReturn(subCode)
    }

    private fun mockPurchase(
        token: String,
        products: List<String>,
        acknowledged: Boolean,
        state: Int,
        obfuscatedAccountId: String?,
    ): Purchase {
        val identifiers = obfuscatedAccountId?.let { id ->
            mock(AccountIdentifiers::class.java).apply {
                `when`(this.obfuscatedAccountId).thenReturn(id)
            }
        }
        return mock(Purchase::class.java).apply {
            `when`(purchaseToken).thenReturn(token)
            `when`(this.products).thenReturn(products)
            `when`(isAcknowledged).thenReturn(acknowledged)
            `when`(purchaseState).thenReturn(state)
            `when`(accountIdentifiers).thenReturn(identifiers)
        }
    }
}
