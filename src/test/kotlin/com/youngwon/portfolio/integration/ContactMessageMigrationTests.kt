package me.youngwon.portfolio.integration

import org.flywaydb.core.Flyway
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.jdbc.datasource.DriverManagerDataSource
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers
import org.testcontainers.oracle.OracleContainer
import org.testcontainers.utility.DockerImageName

@Testcontainers(disabledWithoutDocker = true)
class ContactMessageMigrationTests {
    @Test
    fun `upgrade from the VARCHAR2 schema preserves existing contact IDs and messages`() {
        val dataSource = DriverManagerDataSource(oracle.jdbcUrl, oracle.username, oracle.password)
        Flyway.configure().dataSource(dataSource).target("0.0.2").load().migrate()

        val jdbc = JdbcTemplate(dataSource)
        val existingContacts = listOf(42 to "가".repeat(255), 73 to "문의 본문\n둘째 줄")
        for ((id, message) in existingContacts) {
            jdbc.update(
                "INSERT INTO contact (id, name, email, message, contact_date) VALUES (?, ?, ?, ?, SYSTIMESTAMP)",
                id,
                "Youngwon",
                "youngwon@example.com",
                message,
            )
        }

        Flyway.configure().dataSource(dataSource).load().migrate()

        val migratedContacts = jdbc.query("SELECT id, message FROM contact ORDER BY id") { row, _ ->
            row.getInt("id") to row.getString("message")
        }
        assertEquals(existingContacts, migratedContacts)
    }

    companion object {
        @Container
        @JvmStatic
        val oracle = OracleContainer(DockerImageName.parse("gvenzl/oracle-free:slim-faststart"))
    }
}
