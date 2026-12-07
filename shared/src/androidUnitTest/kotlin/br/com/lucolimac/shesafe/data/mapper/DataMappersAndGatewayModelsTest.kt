package br.com.lucolimac.shesafe.data.mapper

import br.com.lucolimac.shesafe.core.database.entity.HelpRequestEntity
import br.com.lucolimac.shesafe.core.database.entity.SecureContactEntity
import br.com.lucolimac.shesafe.data.model.InfoBipFailureResponse
import br.com.lucolimac.shesafe.data.model.InfoBipRequest
import br.com.lucolimac.shesafe.data.model.InfoBipResponse
import br.com.lucolimac.shesafe.data.model.SmsDevItemRequest
import br.com.lucolimac.shesafe.data.model.SmsDevItemResponse
import br.com.lucolimac.shesafe.domain.entity.InfoBipBody
import br.com.lucolimac.shesafe.domain.entity.InfoBipEntity
import br.com.lucolimac.shesafe.domain.entity.InfoBipFailure
import br.com.lucolimac.shesafe.domain.entity.SmsDevBody
import br.com.lucolimac.shesafe.domain.entity.SmsDevEntity
import br.com.lucolimac.shesafe.feature.contacts.data.mapper.SecureContactFirestoreDto
import br.com.lucolimac.shesafe.feature.contacts.data.mapper.toDomain
import br.com.lucolimac.shesafe.feature.contacts.data.mapper.toEntity
import br.com.lucolimac.shesafe.feature.contacts.data.mapper.toFirestoreDto
import br.com.lucolimac.shesafe.feature.contacts.domain.model.SecureContact
import br.com.lucolimac.shesafe.feature.helprequests.data.mapper.HelpRequestFirestoreDto
import br.com.lucolimac.shesafe.feature.helprequests.data.mapper.toDomain
import br.com.lucolimac.shesafe.feature.helprequests.data.mapper.toEntity
import br.com.lucolimac.shesafe.feature.helprequests.data.mapper.toFirestoreDto
import br.com.lucolimac.shesafe.feature.helprequests.domain.model.HelpRequest
import br.com.lucolimac.shesafe.platform.LocationCoordinates
import dev.gitlive.firebase.firestore.GeoPoint
import dev.gitlive.firebase.firestore.Timestamp
import kotlin.time.Instant
import kotlinx.serialization.json.Json
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

/**
 * JUnit 5 unit tests covering persistence mappers ([SecureContact], [HelpRequest]), network gateway
 * DTO transformations ([InfoBipRequest], [InfoBipResponse], [InfoBipFailureResponse],
 * [SmsDevItemRequest], [SmsDevItemResponse]), and domain gateway entities.
 */
@DisplayName("Mapeadores de persistência, DTOs de rede e entidades de gateway SMS")
class DataMappersAndGatewayModelsTest {

    @Nested
    @DisplayName("SecureContactMappers")
    inner class SecureContactMappersTests {

        @Test
        fun `deve converter SecureContact entre dominio Room Entity e Firestore DTO`() {
            val domain = SecureContact(name = "Maria Silva", phoneNumber = "11999998888")

            val entity: SecureContactEntity = domain.toEntity(userEmail = "maria@shesafe.app")
            assertEquals("11999998888", entity.phoneNumber)
            assertEquals("Maria Silva", entity.name)
            assertEquals("maria@shesafe.app", entity.userEmail)
            assertEquals(domain, entity.toDomain())

            val dto: SecureContactFirestoreDto = domain.toFirestoreDto()
            assertEquals("Maria Silva", dto.name)
            assertEquals("11999998888", dto.phoneNumber)
            assertEquals(domain, dto.toDomain())

            val emptyDto = SecureContactFirestoreDto()
            assertEquals(SecureContact(name = "", phoneNumber = ""), emptyDto.toDomain())
        }
    }

    @Nested
    @DisplayName("HelpRequestMappers")
    inner class HelpRequestMappersTests {

        @Test
        fun `deve converter HelpRequest com coordenadas e id vazio gerando id deterministico na entidade Room`() {
            val instant = Instant.fromEpochMilliseconds(1_735_689_600_450L)
            val request = HelpRequest(
                id = "",
                phoneNumbers = listOf("11999998888", "21988887777"),
                location = LocationCoordinates(latitude = -23.55052, longitude = -46.633308),
                createdAt = instant,
            )

            val entity = request.toEntity(userEmail = "usuaria@shesafe.app")
            assertEquals("hr_1735689600450", entity.id)
            assertEquals("usuaria@shesafe.app", entity.userEmail)
            assertEquals("11999998888,21988887777", entity.phoneNumbersCsv)
            assertEquals(-23.55052, entity.latitude)
            assertEquals(-46.633308, entity.longitude)

            val roundTrip = entity.toDomain()
            assertEquals("hr_1735689600450", roundTrip.id)
            assertEquals(listOf("11999998888", "21988887777"), roundTrip.phoneNumbers)
            assertEquals(request.location, roundTrip.location)
            assertEquals(instant, roundTrip.createdAt)
        }

        @Test
        fun `deve limpar espacos vazios no CSV e retornar location nula quando coordenada estiver incompleta`() {
            val entityMissingLongitude = HelpRequestEntity(
                id = "req_partial",
                userEmail = "usuaria@shesafe.app",
                phoneNumbersCsv = " 11999998888 , , 21988887777 , ",
                latitude = -23.55,
                longitude = null,
                createdAtEpochMs = 1_700_000_000_000L,
            )

            val mapped = entityMissingLongitude.toDomain()
            assertEquals(listOf("11999998888", "21988887777"), mapped.phoneNumbers)
            assertNull(mapped.location)
        }

        @Test
        fun `deve converter HelpRequest para HelpRequestFirestoreDto preservando precisao de milissegundos`() {
            val instant = Instant.fromEpochMilliseconds(1_735_689_601_234L)
            val domain = HelpRequest(
                id = "doc_123",
                phoneNumbers = listOf("11999998888"),
                location = LocationCoordinates(latitude = -22.0087, longitude = -47.8909),
                createdAt = instant,
            )

            val dto = domain.toFirestoreDto()
            val restored = dto.toDomain(documentId = "doc_123")

            assertEquals(domain, restored)
        }

        @Test
        fun `deve descartar coordenadas Null Island 0_0 e tratar campos nulos no HelpRequestFirestoreDto`() {
            val nullIslandDto = HelpRequestFirestoreDto(
                phoneNumbers = listOf("11999998888"),
                location = GeoPoint(latitude = 0.0, longitude = 0.0),
                createdAt = Timestamp(seconds = 1_700_000_000L, nanoseconds = 500_000_000),
            )

            val fromNullIsland = nullIslandDto.toDomain(documentId = "doc_null_island")
            assertNull(fromNullIsland.location)
            assertEquals(Instant.fromEpochMilliseconds(1_700_000_000_500L), fromNullIsland.createdAt)

            val emptyDto = HelpRequestFirestoreDto()
            val fromEmpty = emptyDto.toDomain(documentId = "doc_empty")
            assertTrueOrEmpty(fromEmpty.phoneNumbers)
            assertNull(fromEmpty.location)
            assertEquals(Instant.fromEpochMilliseconds(0L), fromEmpty.createdAt)
        }

        private fun assertTrueOrEmpty(items: List<String>) {
            assertEquals(emptyList<String>(), items)
        }
    }

    @Nested
    @DisplayName("InfoBip DTOs e Entidades")
    inner class InfoBipModelsTests {

        @Test
        fun `deve mapear InfoBipBody para InfoBipRequest e serializar JSON corretamente`() {
            val body = InfoBipBody(
                messages = listOf(
                    InfoBipBody.Message(
                        content = InfoBipBody.Message.Content(text = "Socorro!"),
                        destinations = listOf(
                            InfoBipBody.Message.Destination(to = "5511999998888"),
                            InfoBipBody.Message.Destination(to = "5521988887777"),
                        ),
                    ),
                ),
            )

            val request = InfoBipRequest.fromEntity(body)
            assertEquals(1, request.messages.size)
            assertEquals("Socorro!", request.messages.first().content.text)
            assertEquals(
                listOf("5511999998888", "5521988887777"),
                request.messages.first().destinations.map { it.to },
            )

            val encoded = Json.encodeToString(request)
            assertEquals(request, Json.decodeFromString<InfoBipRequest>(encoded))
        }

        @Test
        fun `deve converter InfoBipResponse com e sem Details para InfoBipEntity`() {
            val response = InfoBipResponse(
                bulkId = "bulk-42",
                messages = listOf(
                    InfoBipResponse.Message(
                        destination = "5511999998888",
                        details = InfoBipResponse.Message.Details(messageCount = 2),
                        messageId = "msg-1",
                        status = InfoBipResponse.Message.Status(
                            description = "Message sent to next instance",
                            groupId = 1,
                            groupName = "PENDING",
                            id = 26,
                            name = "PENDING_ACCEPTED",
                        ),
                    ),
                    InfoBipResponse.Message(
                        destination = "5521988887777",
                        details = null,
                        messageId = "msg-2",
                        status = InfoBipResponse.Message.Status(
                            description = "Delivered",
                            groupId = 3,
                            groupName = "DELIVERED",
                            id = 5,
                            name = "DELIVERED_TO_HANDSET",
                        ),
                    ),
                ),
            )

            val entity = response.toEntity()
            assertEquals("bulk-42", entity.bulkId)
            assertEquals(2, entity.messages.size)
            assertEquals(InfoBipEntity.Message.Details(messageCount = 2), entity.messages[0].details)
            assertNull(entity.messages[1].details)
            assertEquals("PENDING_ACCEPTED", entity.messages[0].status.name)
            assertEquals(3, entity.messages[1].status.groupId)
            assertEquals(InfoBipEntity(bulkId = "", messages = emptyList()), InfoBipResponse().toEntity())
        }

        @Test
        fun `deve converter InfoBipFailureResponse completo para InfoBipFailure`() {
            val failureDto = InfoBipFailureResponse(
                action = "Check destination format",
                description = "Invalid destination address",
                errorCode = "E400",
                resources = listOf(
                    InfoBipFailureResponse.Resource(
                        name = "API Docs",
                        url = "https://www.infobip.com/docs/api",
                    ),
                ),
                violations = listOf(
                    InfoBipFailureResponse.Violation(
                        property = "messages[0].destinations[0].to",
                        violation = "Must be non-blank E.164 digits",
                    ),
                ),
            )

            val expected = InfoBipFailure(
                action = "Check destination format",
                description = "Invalid destination address",
                errorCode = "E400",
                resources = listOf(
                    InfoBipFailure.Resource(
                        name = "API Docs",
                        url = "https://www.infobip.com/docs/api",
                    ),
                ),
                violations = listOf(
                    InfoBipFailure.Violation(
                        property = "messages[0].destinations[0].to",
                        violation = "Must be non-blank E.164 digits",
                    ),
                ),
            )

            assertEquals(expected, failureDto.toEntity())
        }
    }

    @Nested
    @DisplayName("SmsDev DTOs e Entidades")
    inner class SmsDevModelsTests {

        @Test
        fun `deve mapear SmsDevBody e SmsDevItemResponse para entidades de dominio`() {
            val body = SmsDevBody(
                key = "api-key-secret",
                msg = "Preciso de ajuda!",
                number = 11999998888L,
                type = 9,
            )

            val requestDto = SmsDevItemRequest.fromEntity(body)
            assertEquals("api-key-secret", requestDto.key)
            assertEquals("Preciso de ajuda!", requestDto.msg)
            assertEquals(11999998888L, requestDto.number)
            assertEquals(9, requestDto.type)

            val responseDto = SmsDevItemResponse(
                codigo = "1",
                descricao = "MENSAGEM NA FILA",
                id = "sms-999",
                situacao = "OK",
            )
            val expectedEntity = SmsDevEntity(
                codigo = "1",
                descricao = "MENSAGEM NA FILA",
                id = "sms-999",
                situacao = "OK",
            )

            assertEquals(expectedEntity, responseDto.toEntity())
            assertEquals(SmsDevEntity("", "", "", ""), SmsDevItemResponse().toEntity())
        }
    }
}
