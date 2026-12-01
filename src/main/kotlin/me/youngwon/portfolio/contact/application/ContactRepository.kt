package me.youngwon.portfolio.contact.application

import me.youngwon.portfolio.contact.ContactView
import java.time.LocalDateTime

interface ContactRepository {
    fun save(contact: StoredContact)

    fun findContacts(page: Int, size: Int): List<ContactView>
}

data class StoredContact(
    val name: String,
    val email: String,
    val message: String,
    val contactDate: LocalDateTime,
)
