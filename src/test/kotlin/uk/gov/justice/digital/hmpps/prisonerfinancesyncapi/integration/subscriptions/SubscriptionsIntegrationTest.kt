package uk.gov.justice.digital.hmpps.prisonerfinancesyncapi.integration.subscriptions

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.junit.jupiter.MockitoExtension
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.test.web.reactive.server.expectBody
import uk.gov.justice.digital.hmpps.prisonerfinancesyncapi.config.ROLE_PRISONER_FINANCE_SYNC
import uk.gov.justice.digital.hmpps.prisonerfinancesyncapi.integration.IntegrationTestBase
import uk.gov.justice.digital.hmpps.prisonerfinancesyncapi.integration.wiremock.GeneralLedgerApiExtension.Companion.generalLedgerApi
import uk.gov.justice.digital.hmpps.prisonerfinancesyncapi.integration.wiremock.HmppsAuthApiExtension.Companion.hmppsAuth
import uk.gov.justice.digital.hmpps.prisonerfinancesyncapi.integration.wiremock.SubscriptionsApiExtension.Companion.subscriptionsApi
import uk.gov.justice.digital.hmpps.prisonerfinancesyncapi.models.generalledger.SubAccountResponse
import uk.gov.justice.digital.hmpps.prisonerfinancesyncapi.models.subscriptions.CreateSubscriptionRequest
import uk.gov.justice.digital.hmpps.prisonerfinancesyncapi.models.subscriptions.ErrorResponse
import uk.gov.justice.digital.hmpps.prisonerfinancesyncapi.models.subscriptions.SubscriptionResponse
import uk.gov.justice.digital.hmpps.prisonerfinancesyncapi.models.subscriptions.SyncCreateSubscriptionPaymentRequest
import uk.gov.justice.digital.hmpps.prisonerfinancesyncapi.models.subscriptions.SyncCreateSubscriptionRequest
import uk.gov.justice.digital.hmpps.prisonerfinancesyncapi.models.subscriptions.SyncCreateSubscriptionResponse
import uk.gov.justice.digital.hmpps.prisonerfinancesyncapi.models.subscriptions.SyncUpdateSubscriptionRequest
import uk.gov.justice.digital.hmpps.prisonerfinancesyncapi.models.subscriptions.UpdateSubscriptionRequest
import uk.gov.justice.digital.hmpps.prisonerfinancesyncapi.services.IdempotencyService
import uk.gov.justice.digital.hmpps.prisonerfinancesyncapi.services.TimeConversionService
import uk.gov.justice.digital.hmpps.prisonerfinancesyncapi.utils.toPence
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID

@ExtendWith(MockitoExtension::class)
class SubscriptionsIntegrationTest : IntegrationTestBase() {

  val idempotencyService = IdempotencyService()
  val timeConversionService = TimeConversionService()

  val prisonNumber = "A2222AA"
  val subAccountCode = 2101

  @BeforeEach
  fun setup() {
    integrationTestHelpers.clearDB()
    hmppsAuth.stubGrantToken()
    subscriptionsApi.resetAll()
  }

  @Nested
  inner class SyncSubscription {

    val legacyPaymentProfileId = 123456789L
    val idempotencyKey = idempotencyService.genSubscriptionIdempotencyKey(legacyPaymentProfileId)
    val syncCreateSubscriptionRequest = SyncCreateSubscriptionRequest(
      legacyPaymentProfileId = legacyPaymentProfileId,
      amount = BigDecimal(10.0),
      paymentSchedule = CreateSubscriptionRequest.PaymentSchedule.MONDAY,
      startDate = LocalDate.now(),
      endDate = LocalDate.now().plusWeeks(1),
      subscriptionType = "TELE",
      reference = "",
      createdBy = "USER",
      createdAt = LocalDateTime.now(),
      prisonId = "LEI",
      prisonNumber = prisonNumber,
      subAccountCode = subAccountCode,
    )

    val subscriptionResponse = SubscriptionResponse(
      id = UUID.randomUUID(),
      legacyPaymentProfileId = syncCreateSubscriptionRequest.legacyPaymentProfileId,
      amount = syncCreateSubscriptionRequest.amount.toPence(),
      paymentSchedule = SubscriptionResponse.PaymentSchedule.MONDAY,
      startDate = syncCreateSubscriptionRequest.startDate,
      subscriptionType = syncCreateSubscriptionRequest.subscriptionType,
      createdBy = syncCreateSubscriptionRequest.createdBy,
      createdAt = timeConversionService.toUtcInstant(syncCreateSubscriptionRequest.createdAt),
      prisonId = syncCreateSubscriptionRequest.prisonId,
      prisonNumber = syncCreateSubscriptionRequest.prisonNumber,
      subAccountRef = SubscriptionResponse.SubAccountRef.CASH,
      endDate = syncCreateSubscriptionRequest.endDate,
      reference = syncCreateSubscriptionRequest.reference,
    )

    @BeforeEach
    fun stubSubAccountResolution() {
      generalLedgerApi.resetAll()
      val prisonerAccountId = UUID.randomUUID()
      val prisonerSubscriptionsAccountRef = "CASH"
      // Stub prisoner account and sub account
      generalLedgerApi.stubGetAccount(
        reference = prisonNumber,
        returnUuid = prisonerAccountId,
        subAccounts = listOf(
          SubAccountResponse(
            id = UUID.randomUUID(),
            reference = prisonerSubscriptionsAccountRef,
            parentAccountId = prisonerAccountId,
            createdBy = "TEST USER",
            createdAt = Instant.now(),
          ),
        ),
        scenarioName = "Prisoner Account Subscriptions",
      )
    }

    @Test
    fun `should return a 201 when the sync subscription endpoint is called`() {
      subscriptionsApi.stubPostSubscription(idempotencyKey, subscriptionResponse)

      val response = webTestClient.post().uri("/sync/subscriptions")
        .headers(setAuthorisation(roles = listOf(ROLE_PRISONER_FINANCE_SYNC)))
        .bodyValue(syncCreateSubscriptionRequest)
        .exchange()
        .expectStatus().isEqualTo(HttpStatus.CREATED)
        .expectBody<SyncCreateSubscriptionResponse>()
        .returnResult()
        .responseBody!!

      assertThat(response.subscriptionId).isEqualTo(subscriptionResponse.id)
    }

    @Test
    fun `should return a 201 when the same subscription is sent twice`() {
      subscriptionsApi.stubPostSubscription(idempotencyKey, subscriptionResponse)

      val responseOne = webTestClient.post().uri("/sync/subscriptions")
        .headers(setAuthorisation(roles = listOf(ROLE_PRISONER_FINANCE_SYNC)))
        .bodyValue(syncCreateSubscriptionRequest)
        .exchange()
        .expectStatus().isEqualTo(HttpStatus.CREATED)
        .expectBody<SyncCreateSubscriptionResponse>()
        .returnResult()
        .responseBody!!

      val responseTwo = webTestClient.post().uri("/sync/subscriptions")
        .headers(setAuthorisation(roles = listOf(ROLE_PRISONER_FINANCE_SYNC)))
        .bodyValue(syncCreateSubscriptionRequest)
        .exchange()
        .expectStatus().isEqualTo(HttpStatus.CREATED)
        .expectBody<SyncCreateSubscriptionResponse>()
        .returnResult()
        .responseBody!!

      assertThat(responseOne.subscriptionId).isEqualTo(responseTwo.subscriptionId)
    }

    @Test
    fun `should return a 400 when an invalid payload is sent`() {
      webTestClient
        .post()
        .uri("/sync/subscriptions")
        .accept(MediaType.APPLICATION_JSON)
        .contentType(MediaType.APPLICATION_JSON)
        .headers(setAuthorisation(roles = listOf(ROLE_PRISONER_FINANCE_SYNC)))
        .bodyValue(
          """
          {"hello" : "world" }
          """.trimIndent(),
        )
        .exchange()
        .expectStatus().isBadRequest
        .expectBody<ErrorResponse>()
    }

    @Test
    fun `should return a 403 when using the incorrect role`() {
      webTestClient
        .post()
        .uri("/sync/subscriptions")
        .accept(MediaType.APPLICATION_JSON)
        .contentType(MediaType.APPLICATION_JSON)
        .headers(setAuthorisation(roles = listOf("ROLE__INCORRECT_ROLE")))
        .bodyValue(syncCreateSubscriptionRequest)
        .exchange()
        .expectStatus().isForbidden
        .expectBody<ErrorResponse>()
    }

    @Test
    fun `should return a 502 when subscription service returns a 5XX error`() {
      subscriptionsApi.stubPostSubscriptionsReturnsError(500)

      webTestClient
        .post()
        .uri("/sync/subscriptions")
        .accept(MediaType.APPLICATION_JSON)
        .contentType(MediaType.APPLICATION_JSON)
        .headers(setAuthorisation(roles = listOf(ROLE_PRISONER_FINANCE_SYNC)))
        .bodyValue(syncCreateSubscriptionRequest)
        .exchange()
        .expectStatus().isEqualTo(HttpStatus.BAD_GATEWAY)
        .expectBody<ErrorResponse>()
    }
  }

  @Nested
  inner class UpdateSubscription {
    val subscriptionId: UUID = UUID.randomUUID()
    val subscriptionResponse = SubscriptionResponse(
      id = subscriptionId,
      legacyPaymentProfileId = 123456,
      amount = 50,
      paymentSchedule = SubscriptionResponse.PaymentSchedule.WEDNESDAY,
      startDate = LocalDate.now().plusYears(1),
      subscriptionType = "TELE",
      createdBy = "USER",
      createdAt = Instant.now(),
      prisonId = "LEI",
      prisonNumber = "A1234AA",
      subAccountRef = SubscriptionResponse.SubAccountRef.SPENDS,
      endDate = null,
      reference = "ref",
    )

    val syncUpdateSubscriptionRequest = SyncUpdateSubscriptionRequest(
      startDate = LocalDate.now().minusDays(1),
      endDate = LocalDate.now(),
      updatedBy = "TEST",
      comment = "test comment",
    )

    @Test
    fun `should return a 200 when the update subscription endpoint is called`() {
      subscriptionsApi.stubPostSubscriptionUpdate(
        subscriptionId,
        request = UpdateSubscriptionRequest(
          startDate = syncUpdateSubscriptionRequest.startDate,
          endDate = syncUpdateSubscriptionRequest.endDate,
          updatedBy = syncUpdateSubscriptionRequest.updatedBy,
          comment = syncUpdateSubscriptionRequest.comment,
        ),
        response = subscriptionResponse,
      )

      webTestClient.post().uri("/sync/subscriptions/$subscriptionId/update")
        .headers(setAuthorisation(roles = listOf(ROLE_PRISONER_FINANCE_SYNC)))
        .bodyValue(syncUpdateSubscriptionRequest)
        .exchange()
        .expectStatus().isEqualTo(HttpStatus.OK)
    }

    @Test
    fun `should return a 400 when an invalid payload is sent`() {
      webTestClient
        .post()
        .uri("/sync/subscriptions/$subscriptionId/update")
        .accept(MediaType.APPLICATION_JSON)
        .contentType(MediaType.APPLICATION_JSON)
        .headers(setAuthorisation(roles = listOf(ROLE_PRISONER_FINANCE_SYNC)))
        .bodyValue(
          """
          { "startDate" : "hello",
            "endDate" : "world" }
          """.trimIndent(),
        )
        .exchange()
        .expectStatus().isBadRequest
        .expectBody<ErrorResponse>()
    }

    @Test
    fun `should return a 400 when the subscriptions API returns a 400`() {
      subscriptionsApi.stubPostSubscriptionUpdateReturnsError(
        subscriptionId,
        statusCode = 400,
      )

      webTestClient.post().uri("/sync/subscriptions/$subscriptionId/update")
        .headers(setAuthorisation(roles = listOf(ROLE_PRISONER_FINANCE_SYNC)))
        .bodyValue(syncUpdateSubscriptionRequest)
        .exchange()
        .expectStatus().isEqualTo(HttpStatus.BAD_REQUEST)
    }

    @Test
    fun `should return a 403 when using the incorrect role`() {
      webTestClient
        .post()
        .uri("/sync/subscriptions/$subscriptionId/update")
        .accept(MediaType.APPLICATION_JSON)
        .contentType(MediaType.APPLICATION_JSON)
        .headers(setAuthorisation(roles = listOf("ROLE__INCORRECT_ROLE")))
        .bodyValue(syncUpdateSubscriptionRequest)
        .exchange()
        .expectStatus().isForbidden
        .expectBody<ErrorResponse>()
    }

    @Test
    fun `should return a 502 when subscription service returns a 5XX error`() {
      subscriptionsApi.stubPostSubscriptionUpdateReturnsError(
        subscriptionId,
        statusCode = 500,
      )

      webTestClient
        .post()
        .uri("/sync/subscriptions/$subscriptionId/update")
        .accept(MediaType.APPLICATION_JSON)
        .contentType(MediaType.APPLICATION_JSON)
        .headers(setAuthorisation(roles = listOf(ROLE_PRISONER_FINANCE_SYNC)))
        .bodyValue(syncUpdateSubscriptionRequest)
        .exchange()
        .expectStatus().isEqualTo(HttpStatus.BAD_GATEWAY)
        .expectBody<ErrorResponse>()
    }
  }

  @Nested
  inner class PaySubscription {
    @Test
    fun `Should return 501 not implemented when paying a subscription`() {
      val subscriptionId = UUID.randomUUID()

      val subscriptionPaymentRequest = SyncCreateSubscriptionPaymentRequest(
        amount = BigDecimal("1"),
        legacyTransactionId = 123456,
        createdBy = "TEST",
        createdAt = LocalDate.now(),
        description = "test description",
        entrySequence = 1,
        isReversal = false,
        prisonSubAccountReference = "2505:TELE",
      )

      webTestClient
        .post()
        .uri("/sync/subscriptions/{subscriptionId}/pay", subscriptionId)
        .headers(setAuthorisation(roles = listOf(ROLE_PRISONER_FINANCE_SYNC)))
        .contentType(MediaType.APPLICATION_JSON)
        .bodyValue(subscriptionPaymentRequest)
        .exchange()
        .expectStatus().isEqualTo(HttpStatus.NOT_IMPLEMENTED)
    }
  }
}
