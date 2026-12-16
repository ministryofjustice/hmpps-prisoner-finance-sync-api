package uk.gov.justice.digital.hmpps.prisonerfinancesyncapi.models.subscriptions

import io.swagger.v3.oas.annotations.media.Schema
import java.util.UUID

class SyncCreateSubscriptionPaymentResponse(
  @field:Schema(description = "The transaction ID created in the General Ledger", example = "123e4567-e89b-12d3-a456-426655440000")
  val transactionId: UUID,
)
