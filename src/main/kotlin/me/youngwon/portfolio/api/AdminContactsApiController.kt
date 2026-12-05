package me.youngwon.portfolio.api

import me.youngwon.portfolio.contact.ContactQueryUseCase
import me.youngwon.portfolio.generated.api.AdminContactsApi
import me.youngwon.portfolio.generated.model.AdminContact
import org.springframework.http.CacheControl
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.RestController
import java.time.ZoneId

@RestController
class AdminContactsApiController(
    private val contactQueryUseCase: ContactQueryUseCase,
) : AdminContactsApi {
    override fun listAdminContacts(page: Int, size: Int): ResponseEntity<List<AdminContact>> {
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
}
