package me.youngwon.portfolio.api

import jakarta.servlet.http.HttpServletRequest
import me.youngwon.portfolio.contact.ContactQueryUseCase
import me.youngwon.portfolio.generated.api.AdminContactsApi
import me.youngwon.portfolio.generated.model.AdminContact
import org.slf4j.LoggerFactory
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.http.CacheControl
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.server.ResponseStatusException
import org.springframework.web.util.UriUtils
import java.nio.charset.StandardCharsets.UTF_8
import java.time.ZoneId

@RestController
@ConditionalOnProperty(name = ["portfolio.admin.trust-gateway-identity"], havingValue = "true")
class AdminContactsApiController(
    private val contactQueryUseCase: ContactQueryUseCase,
    private val request: HttpServletRequest,
) : AdminContactsApi {
    override fun listAdminContacts(page: Int, size: Int): ResponseEntity<List<AdminContact>> {
        val userId = request.getHeaders("X-User-Id").toList().singleOrNull()
            ?.let { runCatching { UriUtils.decode(it, UTF_8) }.getOrNull() }
            ?.takeIf { it.isNotBlank() && it.none(Char::isISOControl) }
            ?: throw ResponseStatusException(HttpStatus.UNAUTHORIZED)

        logger.info("Contact messages requested by actor={} page={} size={}", userId, page, size)
        val contacts = contactQueryUseCase.listContacts(page, size).map { contact ->
            AdminContact(
                id = contact.id,
                name = contact.name,
                email = contact.email,
                message = contact.message,
                contactDate = contact.contactDate.atZone(ZoneId.of("Asia/Seoul")).toOffsetDateTime(),
            )
        }
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(contacts)
    }

    companion object {
        private val logger = LoggerFactory.getLogger(AdminContactsApiController::class.java)
    }
}
