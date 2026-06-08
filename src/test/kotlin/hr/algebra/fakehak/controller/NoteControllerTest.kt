package hr.algebra.fakehak.controller

import com.fasterxml.jackson.databind.ObjectMapper
import hr.algebra.fakehak.security.JwtAuthenticationFilter
import hr.algebra.fakehak.config.SecurityConfig
import org.springframework.context.annotation.Import
import hr.algebra.fakehak.dto.note.NoteCreateRequestDto
import hr.algebra.fakehak.dto.note.NoteResponseDto
import hr.algebra.fakehak.exception.ResourceNotFoundException
import hr.algebra.fakehak.security.AppUserDetailsService
import hr.algebra.fakehak.security.JwtService
import hr.algebra.fakehak.service.NoteService
import org.junit.jupiter.api.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.eq
import org.mockito.kotlin.whenever
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.http.MediaType
import org.springframework.security.test.context.support.WithMockUser
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import java.time.LocalDateTime

@Import(SecurityConfig::class, JwtAuthenticationFilter::class)
@WebMvcTest(NoteController::class)
class NoteControllerTest {

    @Autowired private lateinit var mockMvc: MockMvc
    private val objectMapper = ObjectMapper().findAndRegisterModules()

    @MockitoBean private lateinit var noteService: NoteService
    @MockitoBean private lateinit var jwtService: JwtService
    @MockitoBean private lateinit var appUserDetailsService: AppUserDetailsService

    private fun makeNoteResponse(id: Long = 1L) = NoteResponseDto(
        id = id,
        content = "Vehicle secured",
        employeeName = "Ana Kovač",
        createdAt = LocalDateTime.now()
    )


    @Test
    @WithMockUser(roles = ["DISPATCHER"])
    fun `addNote - returns 201 for DISPATCHER`() {
        whenever(noteService.addNote(eq(1L), any())).thenReturn(makeNoteResponse())

        mockMvc.post("/api/cases/1/notes") {
            contentType = MediaType.APPLICATION_JSON
            content = objectMapper.writeValueAsString(NoteCreateRequestDto(content = "Vehicle secured", employeeId = 1L))
        }.andExpect {
            status { isCreated() }
            jsonPath("$.content") { value("Vehicle secured") }
            jsonPath("$.employeeName") { value("Ana Kovač") }
        }
    }

    @Test
    @WithMockUser(roles = ["ADMIN"])
    fun `addNote - returns 201 for ADMIN`() {
        whenever(noteService.addNote(eq(1L), any())).thenReturn(makeNoteResponse())

        mockMvc.post("/api/cases/1/notes") {
            contentType = MediaType.APPLICATION_JSON
            content = objectMapper.writeValueAsString(NoteCreateRequestDto(content = "Check complete", employeeId = 1L))
        }.andExpect {
            status { isCreated() }
        }
    }

    @Test
    @WithMockUser(roles = ["USER"])
    fun `addNote - returns 403 for USER role`() {
        mockMvc.post("/api/cases/1/notes") {
            contentType = MediaType.APPLICATION_JSON
            content = objectMapper.writeValueAsString(NoteCreateRequestDto(content = "Unauthorized note", employeeId = 1L))
        }.andExpect {
            status { isForbidden() }
        }
    }

    @Test
    fun `addNote - returns 401 when not authenticated`() {
        mockMvc.post("/api/cases/1/notes") {
            contentType = MediaType.APPLICATION_JSON
            content = objectMapper.writeValueAsString(NoteCreateRequestDto(content = "test", employeeId = 1L))
        }.andExpect {
            status { isUnauthorized() }
        }
    }

    @Test
    @WithMockUser(roles = ["DISPATCHER"])
    fun `addNote - returns 404 when case does not exist`() {
        whenever(noteService.addNote(eq(99L), any()))
            .thenThrow(ResourceNotFoundException("Case not found"))

        mockMvc.post("/api/cases/99/notes") {
            contentType = MediaType.APPLICATION_JSON
            content = objectMapper.writeValueAsString(NoteCreateRequestDto(content = "note", employeeId = 1L))
        }.andExpect {
            status { isNotFound() }
        }
    }


    @Test
    @WithMockUser(roles = ["DISPATCHER"])
    fun `getNotesByCase - returns 200 and ordered list for DISPATCHER`() {
        val notes = listOf(makeNoteResponse(1L), makeNoteResponse(2L))
        whenever(noteService.getNotesByCase(1L)).thenReturn(notes)

        mockMvc.get("/api/cases/1/notes").andExpect {
            status { isOk() }
            jsonPath("$.length()") { value(2) }
        }
    }

    @Test
    @WithMockUser(roles = ["ADMIN"])
    fun `getNotesByCase - returns 200 for ADMIN`() {
        whenever(noteService.getNotesByCase(1L)).thenReturn(emptyList())

        mockMvc.get("/api/cases/1/notes").andExpect {
            status { isOk() }
        }
    }

    @Test
    @WithMockUser(roles = ["USER"])
    fun `getNotesByCase - returns 403 for USER role`() {
        mockMvc.get("/api/cases/1/notes").andExpect {
            status { isForbidden() }
        }
    }

    @Test
    fun `getNotesByCase - returns 401 when not authenticated`() {
        mockMvc.get("/api/cases/1/notes").andExpect {
            status { isUnauthorized() }
        }
    }

    @Test
    @WithMockUser(roles = ["DISPATCHER"])
    fun `getNotesByCase - returns empty list when no notes exist`() {
        whenever(noteService.getNotesByCase(1L)).thenReturn(emptyList())

        mockMvc.get("/api/cases/1/notes").andExpect {
            status { isOk() }
            jsonPath("$.length()") { value(0) }
        }
    }
}
