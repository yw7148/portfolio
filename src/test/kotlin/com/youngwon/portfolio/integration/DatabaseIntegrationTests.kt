package me.youngwon.portfolio.integration

import me.youngwon.portfolio.contact.infra.persistence.ContactJpaRepository
import me.youngwon.portfolio.project.ProjectQueryUseCase
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.testcontainers.service.connection.ServiceConnection
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.http.HttpHeaders
import org.springframework.http.MediaType
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.header
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers
import org.testcontainers.oracle.OracleContainer
import org.testcontainers.utility.DockerImageName

@Testcontainers(disabledWithoutDocker = true)
@AutoConfigureMockMvc
@SpringBootTest(
    properties = [
        "spring.jwt.secret=test-secret",
        "portfolio.admin.trust-gateway-identity=true",
    ],
)
class DatabaseIntegrationTests {
    @Autowired
    private lateinit var mockMvc: MockMvc

    @Autowired
    private lateinit var contactRepository: ContactJpaRepository

    @Autowired
    private lateinit var projectQueryUseCase: ProjectQueryUseCase

    @Autowired
    private lateinit var jdbcTemplate: JdbcTemplate

    @BeforeEach
    fun resetDatabase() {
        jdbcTemplate.update("DELETE FROM project_program")
        jdbcTemplate.update("DELETE FROM program")
        jdbcTemplate.update("DELETE FROM project")
        jdbcTemplate.update("DELETE FROM contact")
    }

    @Test
    fun `contact API persists a 2000-character Korean message in a fresh Oracle schema`() {
        val longMessage = "가나다라".repeat(500)
        val shortMessage = "Hello again"

        postContact(longMessage).andExpect(status().isCreated)
        postContact(shortMessage).andExpect(status().isCreated)

        val savedContacts = contactRepository.findAll()
        val generatedIds = savedContacts.mapNotNull { it.id }

        assertEquals(2, savedContacts.size)
        assertEquals(2, generatedIds.distinct().size)
        assertTrue(generatedIds.all { it > 0 })
        assertEquals(setOf(longMessage, shortMessage), savedContacts.map { it.message }.toSet())
    }

    @Test
    fun `contact API rejects a 2001-character Korean message without inserting a row`() {
        postContact("가".repeat(2001)).andExpect(status().isBadRequest)

        assertEquals(0L, contactRepository.count())
    }

    @Test
    fun `admin contact reads use the gateway identity and return uncached contact messages`() {
        val longMessage = "가나다라".repeat(500)
        postContact("First").andExpect(status().isCreated)
        postContact(longMessage).andExpect(status().isCreated)

        mockMvc.perform(get("/api/v1/contacts")).andExpect(status().isMethodNotAllowed)
        mockMvc.perform(get("/admin-api/contacts")).andExpect(status().isUnauthorized)
        mockMvc.perform(get("/admin-api/contacts").header("X-User-Id", "alice", "bob"))
            .andExpect(status().isUnauthorized)
        mockMvc.perform(get("/admin-api/contacts").header("X-User-Id", "%0Aadmin"))
            .andExpect(status().isUnauthorized)

        mockMvc.perform(adminContactsRequest().param("size", "1"))
            .andExpect(status().isOk)
            .andExpect(header().string(HttpHeaders.CACHE_CONTROL, "no-store"))
            .andExpect(jsonPath("$.length()").value(1))
            .andExpect(jsonPath("$[0].id").isNumber)
            .andExpect(jsonPath("$[0].name").value("Youngwon"))
            .andExpect(jsonPath("$[0].email").value("youngwon@example.com"))
            .andExpect(jsonPath("$[0].message").value(longMessage))
            .andExpect(jsonPath("$[0].contactDate").isString)

        mockMvc.perform(adminContactsRequest().param("size", "1").param("page", "1"))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.length()").value(1))
            .andExpect(jsonPath("$[0].message").value("First"))

        mockMvc.perform(adminContactsRequest().param("size", "101"))
            .andExpect(status().isBadRequest)
    }

    @Test
    fun `project module reads logically related rows`() {
        jdbcTemplate.update(
            "INSERT INTO project (id, category, name, img) VALUES (?, ?, ?, ?)",
            1,
            "backend",
            "Portfolio",
            "portfolio.png",
        )
        jdbcTemplate.update(
            "INSERT INTO program (id, name, icon) VALUES (?, ?, ?)",
            1,
            "Spring Boot",
            "spring.svg",
        )
        jdbcTemplate.update(
            "INSERT INTO project_program (id, program_id, project_id, link) VALUES (?, ?, ?, ?)",
            1,
            1,
            1,
            "https://spring.io",
        )

        val projects = projectQueryUseCase.listProjects()
        assertEquals(1, projects.size)
        assertEquals("Portfolio", projects[0].name)
        assertEquals("backend", projects[0].category)
        assertEquals("portfolio.png", projects[0].img)

        val programs = projectQueryUseCase.listProgramsInProject(projects[0].id)
        assertEquals(1, programs.size)
        assertEquals("Spring Boot", programs[0].name)
        assertEquals("spring.svg", programs[0].icon)
        assertEquals("https://spring.io", programs[0].link)
    }

    private fun adminContactsRequest() = get("/admin-api/contacts")
        .header("X-User-Id", "%EA%B4%80%EB%A6%AC%EC%9E%90")

    private fun postContact(message: String) = mockMvc.perform(
        post("/api/v1/contacts")
            .contentType(MediaType.APPLICATION_JSON)
            .content(
                """
                {
                  "name": "Youngwon",
                  "email": "youngwon@example.com",
                  "message": "$message"
                }
                """.trimIndent(),
            ),
    )

    companion object {
        @Container
        @ServiceConnection
        @JvmStatic
        val oracle = OracleContainer(DockerImageName.parse("gvenzl/oracle-free:slim-faststart"))
    }
}
