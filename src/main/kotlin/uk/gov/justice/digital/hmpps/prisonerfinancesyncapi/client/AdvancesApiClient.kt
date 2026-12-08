package uk.gov.justice.digital.hmpps.prisonerfinancesyncapi.client

import org.springframework.stereotype.Component
import org.springframework.web.reactive.function.client.WebClientResponseException
import uk.gov.justice.digital.hmpps.prisonerfinancesyncapi.clients.advances.AdvanceRecordControllerApi
import uk.gov.justice.digital.hmpps.prisonerfinancesyncapi.clients.advances.AdvanceRepaymentControllerApi
import uk.gov.justice.digital.hmpps.prisonerfinancesyncapi.clients.advances.MigrationControllerApi
import uk.gov.justice.digital.hmpps.prisonerfinancesyncapi.models.advances.AccountAdvanceBalanceResponse
import uk.gov.justice.digital.hmpps.prisonerfinancesyncapi.models.advances.AdvanceMigrationRequest
import uk.gov.justice.digital.hmpps.prisonerfinancesyncapi.models.advances.AdvanceRecordResponse
import uk.gov.justice.digital.hmpps.prisonerfinancesyncapi.models.advances.AdvanceRepaymentResponse
import uk.gov.justice.digital.hmpps.prisonerfinancesyncapi.models.advances.AdvanceUpdateRequest
import uk.gov.justice.digital.hmpps.prisonerfinancesyncapi.models.advances.AdvanceWriteOffRequest
import uk.gov.justice.digital.hmpps.prisonerfinancesyncapi.models.advances.CreateAdvanceRecordRequest
import uk.gov.justice.digital.hmpps.prisonerfinancesyncapi.models.advances.CreateAdvanceRepaymentRequest
import java.util.UUID

@Component
class AdvancesApiClient(
  private val advanceRecordControllerApi: AdvanceRecordControllerApi,
  private val advanceRepaymentControllerApi: AdvanceRepaymentControllerApi,
  private val migrationControllerApi: MigrationControllerApi,
) : ApiClientBase("Advances API") {

  @Throws(WebClientResponseException::class, IllegalStateException::class)
  fun postAdvanceRecord(request: CreateAdvanceRecordRequest, idempotencyKey: UUID): AdvanceRecordResponse {
    log.info("Creating advance for advance number ${request.legacyPaymentProfileId} for prison number ${request.prisonNumber}")
    val response = handleExceptions(
      block = {
        advanceRecordControllerApi.postAdvanceRecord(idempotencyKey, request)
          .block()
      },
    )

    return response ?: throw IllegalStateException("Received null response when creating advance ${request.legacyPaymentProfileId}")
  }

  @Throws(WebClientResponseException::class, IllegalStateException::class)
  fun postAdvanceRepayment(advanceId: UUID, idempotencyKey: UUID, request: CreateAdvanceRepaymentRequest): AdvanceRepaymentResponse {
    log.info("Creating advance repayment for advance UUID $advanceId for amount ${request.amount}")
    val response = handleExceptions(
      block = {
        advanceRepaymentControllerApi.repayAdvance(
          idempotencyKey = idempotencyKey,
          advanceId = advanceId,
          createAdvanceRepaymentRequest = request,
        )
          .block()
      },
    )

    return response
      ?: throw IllegalStateException("Received null response when creating advance repayment for advance $advanceId")
  }

  fun postWriteOffAdvance(advanceId: UUID, request: AdvanceWriteOffRequest, idempotencyKey: UUID?): AdvanceRecordResponse {
    log.info("Writing off advance $advanceId")
    val response = handleExceptions(
      block = {
        advanceRecordControllerApi.writeOffAdvance(
          advanceId = advanceId,
          advanceWriteOffRequest = request,
          idempotencyKey = idempotencyKey,
        )
          .block()
      },
    )
    return response ?: throw IllegalStateException("Received null response when writing off advance {advanceId}")
  }

  fun postMigrateAdvance(request: AdvanceMigrationRequest): AdvanceRecordResponse {
    log.info("Migrating advance ${request.legacyPaymentProfileId}")
    val response = handleExceptions(
      block = {
        migrationControllerApi.migrateAdvance(
          advanceMigrationRequest = request,
        ).block()
      },
    )
    return response ?: throw IllegalStateException("Received null response when migrating advance ${request.legacyPaymentProfileId}")
  }

  fun getAccountAdvanceBalance(prisonNumber: String): AccountAdvanceBalanceResponse {
    log.info("Getting advance account balance for prison number $prisonNumber")

    val response = handleExceptions(
      block = {
        advanceRecordControllerApi.getAccountAdvanceBalance(prisonNumber).block()
      },
    )
    return response ?: throw IllegalStateException("Received null response when retrieving account balance $prisonNumber")
  }

  fun updateAdvance(advanceId: UUID, updateAdvanceRequest: AdvanceUpdateRequest): AdvanceRecordResponse {
    log.info("Updating advance for $advanceId")

    val response = handleExceptions(
      block = {
        advanceRecordControllerApi.updateAdvance(
          advanceId = advanceId,
          advanceUpdateRequest = updateAdvanceRequest,
        ).block()
      },
    )

    return response ?: throw IllegalStateException("Received null response when updating advance $advanceId")
  }
}
