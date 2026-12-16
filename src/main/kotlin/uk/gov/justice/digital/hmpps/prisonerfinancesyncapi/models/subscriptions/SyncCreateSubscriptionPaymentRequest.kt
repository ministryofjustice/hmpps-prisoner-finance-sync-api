package uk.gov.justice.digital.hmpps.prisonerfinancesyncapi.models.subscriptions

import io.swagger.v3.oas.annotations.media.Schema
import java.math.BigDecimal
import java.time.LocalDate

data class SyncCreateSubscriptionPaymentRequest(
  @field:Schema(description = "The amount paid to the subscription", example = "0.5", required = true)
  val amount: BigDecimal,

  @field:Schema(description = "The legacy transaction ID from NOMIS", example = "12345", required = false)
  val legacyTransactionId: Long,

  @field:Schema(description = "The date time when the subscription payment was made", example = "2026-12-03", required = true)
  val createdAt: LocalDate,

  @field:Schema(description = "The username that created this payment", example = "JOHN_USER", required = true)
  val createdBy: String,

  @field:Schema(description = "The description of the payment transaction", example = "A description about this repayment", required = true)
  val description: String,

  @field:Schema(description = "The entry sequence of the transaction", example = "1", required = true)
  val entrySequence: Int,

  @field:Schema(description = "True if the payment request is reversing a payment transaction, defaults to false", required = false)
  val isReversal: Boolean = false,

  @field:Schema(description = "The sub account reference for the prison in this transaction", example = "2505:TELE", required = true)
  val prisonSubAccountReference: String,
)
