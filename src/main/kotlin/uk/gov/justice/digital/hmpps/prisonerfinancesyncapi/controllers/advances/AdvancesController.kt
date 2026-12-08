package uk.gov.justice.digital.hmpps.prisonerfinancesyncapi.controllers.advances

import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.enums.ParameterIn
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.Schema
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.responses.ApiResponses
import io.swagger.v3.oas.annotations.security.SecurityRequirement
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestHeader
import org.springframework.web.bind.annotation.RestController
import uk.gov.justice.digital.hmpps.prisonerfinancesyncapi.config.ROLE_PRISONER_FINANCE_SYNC
import uk.gov.justice.digital.hmpps.prisonerfinancesyncapi.config.TAG_ADVANCES
import uk.gov.justice.digital.hmpps.prisonerfinancesyncapi.models.advances.AdvanceRecordResponse
import uk.gov.justice.digital.hmpps.prisonerfinancesyncapi.models.advances.AdvanceUpdateRequest
import uk.gov.justice.digital.hmpps.prisonerfinancesyncapi.models.advances.SyncAdvanceRepayResponse
import uk.gov.justice.digital.hmpps.prisonerfinancesyncapi.models.advances.SyncAdvanceWriteOffResponse
import uk.gov.justice.digital.hmpps.prisonerfinancesyncapi.models.advances.SyncCreateAdvanceRecordRequest
import uk.gov.justice.digital.hmpps.prisonerfinancesyncapi.models.advances.SyncCreateAdvanceRecordResponse
import uk.gov.justice.digital.hmpps.prisonerfinancesyncapi.models.advances.SyncCreateAdvanceRepayRequest
import uk.gov.justice.digital.hmpps.prisonerfinancesyncapi.models.advances.SyncCreateAdvanceWriteOffRequest
import uk.gov.justice.digital.hmpps.prisonerfinancesyncapi.models.advances.SyncMigrateAdvanceRecordRequest
import uk.gov.justice.digital.hmpps.prisonerfinancesyncapi.services.AdvancesService
import uk.gov.justice.hmpps.kotlin.common.ErrorResponse
import java.util.UUID

@Tag(name = TAG_ADVANCES)
@RestController
class AdvancesController(private val advancesService: AdvancesService) {

  @Operation(
    summary = "Create a new Advance record",
    description = "Creates a new Advance record for the specified prisoner in the advance service",
  )
  @ApiResponses(
    value = [
      ApiResponse(
        responseCode = "201",
        description = "Advance record created.",
        content = [Content(schema = Schema(implementation = SyncCreateAdvanceRecordResponse::class))],
      ),
      ApiResponse(
        responseCode = "400",
        description = "Bad request - invalid input data.",
        content = [Content(schema = Schema(implementation = ErrorResponse::class))],
      ),
      ApiResponse(
        responseCode = "401",
        description = "Unauthorized - requires a valid OAuth2 token",
        content = [Content(schema = Schema(implementation = ErrorResponse::class))],
      ),
      ApiResponse(
        responseCode = "403",
        description = "Forbidden - requires an appropriate role",
        content = [Content(schema = Schema(implementation = ErrorResponse::class))],
      ),
      ApiResponse(
        responseCode = "500",
        description = "Internal Server Error - An unexpected error occurred.",
        content = [Content(schema = Schema(implementation = ErrorResponse::class))],
      ),
      ApiResponse(
        responseCode = "502",
        description = "A dependency error occurred.",
        content = [Content(schema = Schema(implementation = ErrorResponse::class))],
      ),
    ],
  )
  @SecurityRequirement(name = "bearer-jwt", scopes = [ROLE_PRISONER_FINANCE_SYNC])
  @PreAuthorize("hasAnyAuthority('$ROLE_PRISONER_FINANCE_SYNC')")
  @PostMapping("/sync/advances")
  fun postAdvance(@RequestBody createAdvanceRequest: SyncCreateAdvanceRecordRequest): ResponseEntity<SyncCreateAdvanceRecordResponse> {
    val syncCreateAdvanceRecordResponse = advancesService.createAdvance(createAdvanceRequest)
    return ResponseEntity.status(201).body(syncCreateAdvanceRecordResponse)
  }

  @Operation(
    summary = "Write off an existing Advance record",
    description = "Write off an existing Advance record",
  )
  @ApiResponses(
    value = [
      ApiResponse(
        responseCode = "201",
        description = "Advance record written off.",
        content = [Content(schema = Schema(implementation = SyncAdvanceWriteOffResponse::class))],
      ),
      ApiResponse(
        responseCode = "400",
        description = "Bad request - invalid input data.",
        content = [Content(schema = Schema(implementation = ErrorResponse::class))],
      ),
      ApiResponse(
        responseCode = "401",
        description = "Unauthorized - requires a valid OAuth2 token",
        content = [Content(schema = Schema(implementation = ErrorResponse::class))],
      ),
      ApiResponse(
        responseCode = "403",
        description = "Forbidden - requires an appropriate role",
        content = [Content(schema = Schema(implementation = ErrorResponse::class))],
      ),
      ApiResponse(
        responseCode = "404",
        description = "Not Found - Advance was not found.",
        content = [Content(schema = Schema(implementation = ErrorResponse::class))],
      ),
      ApiResponse(
        responseCode = "500",
        description = "Internal Server Error - An unexpected error occurred.",
        content = [Content(schema = Schema(implementation = ErrorResponse::class))],
      ),
      ApiResponse(
        responseCode = "502",
        description = "The Advance Service is not available or throwing an error",
        content = [Content(schema = Schema(implementation = ErrorResponse::class))],
      ),
    ],
  )
  @SecurityRequirement(name = "bearer-jwt", scopes = [ROLE_PRISONER_FINANCE_SYNC])
  @PreAuthorize("hasAnyAuthority('$ROLE_PRISONER_FINANCE_SYNC')")
  @PostMapping("/sync/advances/{advanceId}/write-off")
  fun postAdvanceWriteOff(
    @PathVariable advanceId: UUID,
    @RequestBody advanceWriteOffRequest: SyncCreateAdvanceWriteOffRequest,
    // NB. as this idempotency key comes from Syscon and not our service
    // it's important we disable any WRT transaction once we start synching Prison Transaction
    // or else this will result in duplicated transactions in GL
    @Parameter(
      name = "Idempotency-Key",
      `in` = ParameterIn.HEADER,
      required = false,
      description = "An Idempotency Key to ensure that write-offs are not repeated",
    )
    @RequestHeader(
      "Idempotency-Key",
      required = false,
    )
    // TODO make this not nullable as soon as syscon updates their implementation
    // Once made not nullable add a 400 test
    @Valid idempotencyKey: UUID? = null,
  ): ResponseEntity<SyncAdvanceWriteOffResponse> {
    val response = advancesService.writeOffAdvance(
      advanceId = advanceId,
      syncAdvanceWriteOffRequest = advanceWriteOffRequest,
      idempotencyKey = idempotencyKey,
    )
    return ResponseEntity.status(201).body(response)
  }

  @Operation(
    summary = "Repay an existing advance",
    description = "Repay an existing advance",
  )
  @ApiResponses(
    value = [
      ApiResponse(
        responseCode = "201",
        description = "Advance repayment created.",
        content = [Content(schema = Schema(implementation = SyncAdvanceRepayResponse::class))],
      ),
      ApiResponse(
        responseCode = "400",
        description = "Bad request - invalid input data.",
        content = [Content(schema = Schema(implementation = ErrorResponse::class))],
      ),
      ApiResponse(
        responseCode = "401",
        description = "Unauthorized - requires a valid OAuth2 token",
        content = [Content(schema = Schema(implementation = ErrorResponse::class))],
      ),
      ApiResponse(
        responseCode = "403",
        description = "Forbidden - requires an appropriate role",
        content = [Content(schema = Schema(implementation = ErrorResponse::class))],
      ),
      ApiResponse(
        responseCode = "404",
        description = "Not found - advance Id not found",
        content = [Content(schema = Schema(implementation = ErrorResponse::class))],
      ),
      ApiResponse(
        responseCode = "500",
        description = "Internal Server Error - An unexpected error occurred.",
        content = [Content(schema = Schema(implementation = ErrorResponse::class))],
      ),
      ApiResponse(
        responseCode = "502",
        description = "A dependency error occurred.",
        content = [Content(schema = Schema(implementation = ErrorResponse::class))],
      ),
    ],
  )
  @SecurityRequirement(name = "bearer-jwt", scopes = [ROLE_PRISONER_FINANCE_SYNC])
  @PreAuthorize("hasAnyAuthority('$ROLE_PRISONER_FINANCE_SYNC')")
  @PostMapping("/sync/advances/{advanceId}/repay")
  fun postAdvanceRepay(
    @PathVariable advanceId: UUID,
    @Valid
    @RequestBody createAdvanceRepayRequest: SyncCreateAdvanceRepayRequest,
  ): ResponseEntity<SyncAdvanceRepayResponse> {
    val response = advancesService.createAdvanceRepayment(advanceId, createAdvanceRepayRequest)

    return ResponseEntity.status(201).body(
      SyncAdvanceRepayResponse(
        repaymentTransactionId = response.repaymentTransactionId,
      ),
    )
  }

  @Operation(
    summary = "Migrate advances",
    description = "Migrate advances",
  )
  @ApiResponses(
    value = [
      ApiResponse(
        responseCode = "201",
        description = "Advance record migrated.",
        content = [Content(schema = Schema(implementation = SyncCreateAdvanceRecordResponse::class))],
      ),
      ApiResponse(
        responseCode = "400",
        description = "Bad request - invalid input data.",
        content = [Content(schema = Schema(implementation = ErrorResponse::class))],
      ),
      ApiResponse(
        responseCode = "401",
        description = "Unauthorized - requires a valid OAuth2 token",
        content = [Content(schema = Schema(implementation = ErrorResponse::class))],
      ),
      ApiResponse(
        responseCode = "403",
        description = "Forbidden - requires an appropriate role",
        content = [Content(schema = Schema(implementation = ErrorResponse::class))],
      ),
      ApiResponse(
        responseCode = "500",
        description = "Internal Server Error - An unexpected error occurred.",
        content = [Content(schema = Schema(implementation = ErrorResponse::class))],
      ),
      ApiResponse(
        responseCode = "502",
        description = "A dependency error occurred.",
        content = [Content(schema = Schema(implementation = ErrorResponse::class))],
      ),
    ],
  )
  @SecurityRequirement(name = "bearer-jwt", scopes = [ROLE_PRISONER_FINANCE_SYNC])
  @PreAuthorize("hasAnyAuthority('$ROLE_PRISONER_FINANCE_SYNC')")
  @PostMapping("/migrate/advances")
  fun migrateAdvance(
    @RequestBody migrateAdvanceRequest: SyncMigrateAdvanceRecordRequest,
  ): ResponseEntity<SyncCreateAdvanceRecordResponse> {
    val response: SyncCreateAdvanceRecordResponse = advancesService.migrateAdvance(migrateAdvanceRequest)

    return ResponseEntity.status(HttpStatus.CREATED).body(response)
  }

  @Operation(
    summary = "Update advance",
    description = "Update an advance comment",
  )
  @ApiResponses(
    value = [
      ApiResponse(
        responseCode = "200",
        description = "Advance record updated.",
        content = [Content(schema = Schema(implementation = AdvanceRecordResponse::class))],
      ),
      ApiResponse(
        responseCode = "400",
        description = "Bad request - invalid input data.",
        content = [Content(schema = Schema(implementation = ErrorResponse::class))],
      ),
      ApiResponse(
        responseCode = "401",
        description = "Unauthorized - requires a valid OAuth2 token",
        content = [Content(schema = Schema(implementation = ErrorResponse::class))],
      ),
      ApiResponse(
        responseCode = "403",
        description = "Forbidden - requires an appropriate role",
        content = [Content(schema = Schema(implementation = ErrorResponse::class))],
      ),
      ApiResponse(
        responseCode = "404",
        description = "Not found - advance was not found.",
        content = [Content(schema = Schema(implementation = ErrorResponse::class))],
      ),
      ApiResponse(
        responseCode = "500",
        description = "Internal Server Error - An unexpected error occurred.",
        content = [Content(schema = Schema(implementation = ErrorResponse::class))],
      ),
      ApiResponse(
        responseCode = "502",
        description = "A dependency error occurred.",
        content = [Content(schema = Schema(implementation = ErrorResponse::class))],
      ),
    ],
  )
  @SecurityRequirement(name = "bearer-jwt", scopes = [ROLE_PRISONER_FINANCE_SYNC])
  @PreAuthorize("hasAnyAuthority('$ROLE_PRISONER_FINANCE_SYNC')")
  @PostMapping("/sync/advances/{advanceId}/update")
  fun updateAdvance(
    @PathVariable advanceId: UUID,
    @RequestBody updateAdvanceRequest: AdvanceUpdateRequest,
  ): ResponseEntity<AdvanceRecordResponse> {
    val response = advancesService.updateAdvance(advanceId, updateAdvanceRequest)

    return ResponseEntity.status(HttpStatus.OK).body(response)
  }
}
