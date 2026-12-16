package uk.gov.justice.digital.hmpps.prisonerfinancesyncapi.controllers.subscriptions

import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.Schema
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.responses.ApiResponses
import io.swagger.v3.oas.annotations.security.SecurityRequirement
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RestController
import uk.gov.justice.digital.hmpps.prisonerfinancesyncapi.config.ROLE_PRISONER_FINANCE_SYNC
import uk.gov.justice.digital.hmpps.prisonerfinancesyncapi.config.TAG_SUBSCRIPTIONS
import uk.gov.justice.digital.hmpps.prisonerfinancesyncapi.models.subscriptions.SyncCreateSubscriptionPaymentRequest
import uk.gov.justice.digital.hmpps.prisonerfinancesyncapi.models.subscriptions.SyncCreateSubscriptionPaymentResponse
import uk.gov.justice.digital.hmpps.prisonerfinancesyncapi.models.subscriptions.SyncCreateSubscriptionRequest
import uk.gov.justice.digital.hmpps.prisonerfinancesyncapi.models.subscriptions.SyncCreateSubscriptionResponse
import uk.gov.justice.digital.hmpps.prisonerfinancesyncapi.models.subscriptions.SyncUpdateSubscriptionRequest
import uk.gov.justice.digital.hmpps.prisonerfinancesyncapi.models.subscriptions.SyncUpdateSubscriptionResponse
import uk.gov.justice.digital.hmpps.prisonerfinancesyncapi.services.SubscriptionsService
import uk.gov.justice.hmpps.kotlin.common.ErrorResponse
import java.util.UUID

@Tag(name = TAG_SUBSCRIPTIONS)
@RestController
class SubscriptionController(private val subscriptionsService: SubscriptionsService) {

  @Operation(
    summary = "Create a new subscription record for a prisoner",
    description = "Create a new subscription record for a prisoner",
  )
  @PostMapping(
    path = ["/sync/subscriptions"],
    consumes = [MediaType.APPLICATION_JSON_VALUE],
  )
  @ApiResponses(
    value = [
      ApiResponse(
        responseCode = "201",
        description = "Subscription record created",
        content = [Content(schema = Schema(implementation = SyncCreateSubscriptionResponse::class))],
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
        description = "Internal server error.",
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
  @PreAuthorize("hasAnyAuthority('${ROLE_PRISONER_FINANCE_SYNC}')")
  fun createSubscription(
    @RequestBody
    @Valid request: SyncCreateSubscriptionRequest,
  ): ResponseEntity<SyncCreateSubscriptionResponse> {
    val response = subscriptionsService.createSubscription(request)
    return ResponseEntity.status(HttpStatus.CREATED).body(response)
  }

  @Operation(
    summary = "Update a subscription record for a prisoner",
    description = "Update a subscription record for a prisoner",
  )
  @PostMapping(
    path = ["/sync/subscriptions/{subscriptionId}/update"],
    consumes = [MediaType.APPLICATION_JSON_VALUE],
  )
  @ApiResponses(
    value = [
      ApiResponse(
        responseCode = "200",
        description = "Subscription record updated",
        content = [Content(schema = Schema(implementation = SyncUpdateSubscriptionResponse::class))],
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
        description = "Subscription not found",
        content = [Content(schema = Schema(implementation = ErrorResponse::class))],
      ),
      ApiResponse(
        responseCode = "500",
        description = "Internal server error.",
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
  @PreAuthorize("hasAnyAuthority('${ROLE_PRISONER_FINANCE_SYNC}')")
  fun updateSubscription(
    @PathVariable subscriptionId: UUID,
    @Valid @RequestBody request: SyncUpdateSubscriptionRequest,
  ): ResponseEntity<SyncUpdateSubscriptionResponse> {
    val updatedSubscription = subscriptionsService.updateSubscription(subscriptionId, request)
    return ResponseEntity.ok(SyncUpdateSubscriptionResponse(startDate = updatedSubscription.startDate, endDate = updatedSubscription.endDate))
  }

  @Operation(
    summary = "Make payment for a subscription",
    description = "Make payment for a subscription",
  )
  @PostMapping(
    path = ["/sync/subscriptions/{subscriptionId}/pay"],
    consumes = [MediaType.APPLICATION_JSON_VALUE],
  )
  @ApiResponses(
    value = [
      ApiResponse(
        responseCode = "501",
        description = "Method not implemented.",
        content = [Content(schema = Schema(implementation = ErrorResponse::class))],
      ),
    ],
  )
  @SecurityRequirement(name = "bearer-jwt", scopes = [ROLE_PRISONER_FINANCE_SYNC])
  @PreAuthorize("hasAnyAuthority('${ROLE_PRISONER_FINANCE_SYNC}')")
  fun paySubscription(
    @PathVariable subscriptionId: UUID,
    @Valid @RequestBody request: SyncCreateSubscriptionPaymentRequest,
  ): ResponseEntity<SyncCreateSubscriptionPaymentResponse> = ResponseEntity.status(HttpStatus.NOT_IMPLEMENTED).body(
    SyncCreateSubscriptionPaymentResponse(
      transactionId = UUID.randomUUID(),
    ),
  )
}
