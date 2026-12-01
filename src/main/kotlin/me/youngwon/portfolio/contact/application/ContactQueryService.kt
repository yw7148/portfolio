package me.youngwon.portfolio.contact.application

import me.youngwon.portfolio.contact.ContactQueryUseCase
import me.youngwon.portfolio.contact.ContactView
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class ContactQueryService(
    private val contactRepository: ContactRepository,
) : ContactQueryUseCase {
    @Transactional(readOnly = true)
    override fun listContacts(page: Int, size: Int): List<ContactView> = contactRepository.findContacts(page, size)
}
