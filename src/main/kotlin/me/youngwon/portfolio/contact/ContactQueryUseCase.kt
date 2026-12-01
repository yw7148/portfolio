package me.youngwon.portfolio.contact

import java.time.LocalDateTime

interface ContactQueryUseCase {
    fun listContacts(page: Int, size: Int): List<ContactView>
}

data class ContactView(
    val id: Int,
    val name: String,
    val email: String,
    val message: String,
    val contactDate: LocalDateTime,
)
