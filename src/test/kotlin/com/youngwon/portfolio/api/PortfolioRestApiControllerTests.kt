package me.youngwon.portfolio.api

import me.youngwon.portfolio.contact.ContactQueryUseCase
import me.youngwon.portfolio.contact.ContactSubmission
import me.youngwon.portfolio.contact.ContactUseCase
import me.youngwon.portfolio.project.ProgramView
import me.youngwon.portfolio.project.ProjectQueryUseCase
import me.youngwon.portfolio.project.ProjectView
import org.junit.jupiter.api.Test
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.verifyNoInteractions
import org.mockito.Mockito.`when`
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.http.MediaType
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status

@WebMvcTest(ProjectsApiController::class, ContactsApiController::class, AdminContactsApiController::class)
class PortfolioRestApiControllerTests {
    @Autowired
    private lateinit var mockMvc: MockMvc

    @MockitoBean
    private lateinit var projectQueryUseCase: ProjectQueryUseCase

    @MockitoBean
    private lateinit var contactUseCase: ContactUseCase

    @MockitoBean
    private lateinit var contactQueryUseCase: ContactQueryUseCase

    @Test
    fun `list projects returns json payload`() {
        `when`(projectQueryUseCase.listProjects()).thenReturn(
            listOf(
                ProjectView(
                    id = 1,
                    name = "Portfolio",
                    category = "backend",
                    img = "portfolio.png",
                ),
            ),
        )

        mockMvc.perform(get("/api/v1/projects"))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$[0].id").value(1))
            .andExpect(jsonPath("$[0].name").value("Portfolio"))
            .andExpect(jsonPath("$[0].category").value("backend"))
            .andExpect(jsonPath("$[0].img").value("portfolio.png"))
    }

    @Test
    fun `list project programs returns json payload`() {
        `when`(projectQueryUseCase.listProgramsInProject(1)).thenReturn(
            listOf(
                ProgramView(
                    name = "Spring Boot",
                    icon = "spring.svg",
                    link = "https://spring.io",
                ),
            ),
        )

        mockMvc.perform(get("/api/v1/projects/1/programs"))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$[0].name").value("Spring Boot"))
            .andExpect(jsonPath("$[0].icon").value("spring.svg"))
            .andExpect(jsonPath("$[0].link").value("https://spring.io"))
    }

    @Test
    fun `contact returns created response`() {
        `when`(contactUseCase.createContact(anyContactSubmission())).thenReturn(true)

        mockMvc.perform(
            post("/api/v1/contacts")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                      "name": "Youngwon",
                      "email": "youngwon@example.com",
                      "message": "Hello"
                    }
                    """.trimIndent(),
                ),
        )
            .andExpect(status().isCreated)
            .andExpect(jsonPath("$.success").value(true))
    }

    @Test
    fun `contact rejects blank name`() {
        postContact(
            name = "   ",
            email = "youngwon@example.com",
            message = "Hello",
        )
            .andExpect(status().isBadRequest)
            .andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
            .andExpect(jsonPath("$.message").value("Request validation failed."))

        verifyNoInteractions(contactUseCase)
    }

    @Test
    fun `contact rejects invalid email`() {
        postContact(
            name = "Youngwon",
            email = "not-email",
            message = "Hello",
        )
            .andExpect(status().isBadRequest)
            .andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
            .andExpect(jsonPath("$.message").value("Request validation failed."))

        verifyNoInteractions(contactUseCase)
    }

    @Test
    fun `contact rejects too long message`() {
        postContact(
            name = "Youngwon",
            email = "youngwon@example.com",
            message = "a".repeat(2001),
        )
            .andExpect(status().isBadRequest)
            .andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
            .andExpect(jsonPath("$.message").value("Request validation failed."))

        verifyNoInteractions(contactUseCase)
    }

    @Test
    fun `legacy portfolio page route is not served`() {
        mockMvc.perform(get("/portfolio"))
            .andExpect(status().isNotFound)
    }

    @Test
    fun `legacy root route is not served`() {
        mockMvc.perform(get("/"))
            .andExpect(status().isNotFound)
    }

    @Test
    fun `admin contacts can be tested directly without authentication headers`() {
        `when`(contactQueryUseCase.listContacts(0, 20)).thenReturn(emptyList())

        mockMvc.perform(get("/admin-api/contacts"))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.length()").value(0))
    }

    private fun postContact(
        name: String,
        email: String,
        message: String,
    ) = mockMvc.perform(
        post("/api/v1/contacts")
            .contentType(MediaType.APPLICATION_JSON)
            .content(
                """
                {
                  "name": "$name",
                  "email": "$email",
                  "message": "$message"
                }
                """.trimIndent(),
            ),
    )

    private fun anyContactSubmission(): ContactSubmission {
        any(ContactSubmission::class.java)
        return ContactSubmission(
            name = "Youngwon",
            email = "youngwon@example.com",
            message = "Hello",
        )
    }
}
