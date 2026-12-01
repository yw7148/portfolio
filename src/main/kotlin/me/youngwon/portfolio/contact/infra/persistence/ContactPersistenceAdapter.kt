package me.youngwon.portfolio.contact.infra.persistence

import me.youngwon.portfolio.contact.ContactView
import me.youngwon.portfolio.contact.application.ContactRepository
import me.youngwon.portfolio.contact.application.StoredContact
import org.springframework.data.domain.PageRequest
import org.springframework.stereotype.Repository

@Repository
class ContactPersistenceAdapter(
    private val contactJpaRepository: ContactJpaRepository,
) : ContactRepository {
    override fun save(contact: StoredContact) {
        contactJpaRepository.save(
            ContactJpaEntity(
                name = contact.name,
                email = contact.email,
                message = contact.message,
                contactDate = contact.contactDate,
            ),
        )
    }

    override fun findContacts(page: Int, size: Int): List<ContactView> =
        contactJpaRepository.findAllByOrderByContactDateDescIdDesc(PageRequest.of(page, size)).map { contact ->
            ContactView(
                id = requireNotNull(contact.id),
                name = contact.name,
                email = contact.email,
                message = contact.message,
                contactDate = contact.contactDate,
            )
        }
}
