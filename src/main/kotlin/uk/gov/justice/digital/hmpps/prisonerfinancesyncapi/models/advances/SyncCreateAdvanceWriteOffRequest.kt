package uk.gov.justice.digital.hmpps.prisonerfinancesyncapi.models.advances

import io.swagger.v3.oas.annotations.media.Schema
import java.math.BigDecimal
import java.time.LocalDateTime

data class SyncCreateAdvanceWriteOffRequest(
  @field:Schema(description = "The date and time of the written off advance", example = "2024-06-18T00:00:00.000000", required = true)
  val writeOffDateTime: LocalDateTime,

  @field:Schema(description = "The username that wrote off this advance", example = "JOHN_USER", required = true)
  val writtenOffBy: String,

  @field:Schema(description = "The amount written off", example = "10.10", required = true)
  val writtenOffAmount: BigDecimal,

  @field:Schema(description = "True if the write-off is a reversal of an advance write-off [in NOMIS if transaction type is WRT and account 4104 has a CR posting]", required = false)
  val isReversal: Boolean = false,
)
