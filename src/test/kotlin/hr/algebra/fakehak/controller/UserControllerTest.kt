package hr.algebra.fakehak.controller

import com.fasterxml.jackson.databind.ObjectMapper
import hr.algebra.fakehak.security.JwtAuthenticationFilter
import hr.algebra.fakehak.config.SecurityConfig
import org.springframework.context.annotation.Import
import hr.algebra.fakehak.dto.user.UserRegistrationRequestDto
import hr.algebra.fakehak.dto.user.UserResponseDto
import hr.algebra.fakehak.dto.user.UserUpdateRequestDto
import hr.algebra.fakehak.enum.AccountStatus
import hr.algebra.fakehak.exception.DuplicateResourceException
import hr.algebra.fakehak.exception.ResourceNotFoundException
import hr.algebra.fakehak.security.AppUserDetailsService
import hr.algebra.fakehak.security.JwtService
import hr.algebra.fakehak.service.UserService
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
import org.springframework.test.web.servlet.delete
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import org.springframework.test.web.servlet.put
import java.time.LocalDateTime

@Import(SecurityConfig::class, JwtAuthenticationFilter::class)
@WebMvcTest(UserController::class)
class UserControllerTest {

    @Autowired private lateinit var mockMvc: MockMvc
    private val objectMapper = ObjectMapper().findAndRegisterModules()

    @MockitoBean private lateinit var userService: UserService
    @MockitoBean private lateinit var jwtService: JwtService
    @MockitoBean private lateinit var appUserDetailsService: AppUserDetailsService

    private fun makeUserResponse(id: Long = 1L, email: String = "ivan@test.com") = UserResponseDto(
        id = id,
        firstName = "Ivan", lastName = "Horvat",
        phoneNumber = "091111", email = email,
        accountStatus = AccountStatus.ACTIVE,
        vehicles = emptyList(),
        createdAt = LocalDateTime.now()
    )


    @Test
    fun `register - returns 201 and created user`() {
        val request = UserRegistrationRequestDto(
            firstName = "Ivan", lastName = "Horvat",
            phoneNumber = "091111", email = "ivan@test.com", password = "secret123"
        )
        whenever(userService.register(any())).thenReturn(makeUserResponse())

        mockMvc.post("/api/users/register") {
            contentType = MediaType.APPLICATION_JSON
            content = objectMapper.writeValueAsString(request)
        }.andExpect {
            status { isCreated() }
            jsonPath("$.email") { value("ivan@test.com") }
        }
    }

    @Test
    fun `register - returns 409 when email already exists`() {
        whenever(userService.register(any())).thenThrow(DuplicateResourceException("Email already registered"))

        mockMvc.post("/api/users/register") {
            contentType = MediaType.APPLICATION_JSON
            content = objectMapper.writeValueAsString(
                UserRegistrationRequestDto("A", "B", "091", "dup@test.com", "pass123")
            )
        }.andExpect {
            status { isConflict() }
        }
    }

    @Test
    fun `register - returns 400 when email format is invalid`() {
        mockMvc.post("/api/users/register") {
            contentType = MediaType.APPLICATION_JSON
            content = objectMapper.writeValueAsString(
                UserRegistrationRequestDto("A", "B", "091", "not-an-email", "pass123")
            )
        }.andExpect {
            status { isBadRequest() }
        }
    }

    @Test
    fun `register - returns 400 when password is too short`() {
        mockMvc.post("/api/users/register") {
            contentType = MediaType.APPLICATION_JSON
            content = objectMapper.writeValueAsString(
                UserRegistrationRequestDto("A", "B", "091", "a@b.com", "123")
            )
        }.andExpect {
            status { isBadRequest() }
        }
    }


    @Test
    @WithMockUser(username = "ivan@test.com", roles = ["USER"])
    fun `getMe - returns 200 and current user`() {
        whenever(userService.getByUsername("ivan@test.com")).thenReturn(makeUserResponse())

        mockMvc.get("/api/users/me").andExpect {
            status { isOk() }
            jsonPath("$.email") { value("ivan@test.com") }
        }
    }

    @Test
    fun `getMe - returns 401 when not authenticated`() {
        mockMvc.get("/api/users/me").andExpect {
            status { isUnauthorized() }
        }
    }


    @Test
    @WithMockUser(roles = ["USER"])
    fun `getById - returns 200 when user exists`() {
        whenever(userService.getById(1L)).thenReturn(makeUserResponse(id = 1L))

        mockMvc.get("/api/users/1").andExpect {
            status { isOk() }
            jsonPath("$.id") { value(1) }
        }
    }

    @Test
    @WithMockUser(roles = ["USER"])
    fun `getById - returns 404 when user does not exist`() {
        whenever(userService.getById(99L)).thenThrow(ResourceNotFoundException("User not found"))

        mockMvc.get("/api/users/99").andExpect {
            status { isNotFound() }
        }
    }


    @Test
    @WithMockUser(roles = ["ADMIN"])
    fun `getAll - returns 200 and list of users`() {
        whenever(userService.getAll()).thenReturn(listOf(makeUserResponse(1L, "a@t.com"), makeUserResponse(2L, "b@t.com")))

        mockMvc.get("/api/users").andExpect {
            status { isOk() }
            jsonPath("$.length()") { value(2) }
        }
    }


    @Test
    @WithMockUser(roles = ["USER"])
    fun `update - returns 200 with updated user`() {
        val request = UserUpdateRequestDto(firstName = "Novo")
        whenever(userService.update(eq(1L), any())).thenReturn(makeUserResponse())

        mockMvc.put("/api/users/1") {
            contentType = MediaType.APPLICATION_JSON
            content = objectMapper.writeValueAsString(request)
        }.andExpect {
            status { isOk() }
        }
    }


    @Test
    @WithMockUser(roles = ["ADMIN"])
    fun `delete - returns 204 when user is deleted`() {
        mockMvc.delete("/api/users/1").andExpect {
            status { isNoContent() }
        }
    }

    @Test
    @WithMockUser(roles = ["ADMIN"])
    fun `delete - returns 404 when user does not exist`() {
        whenever(userService.delete(99L)).thenThrow(ResourceNotFoundException("User not found"))

        mockMvc.delete("/api/users/99").andExpect {
            status { isNotFound() }
        }
    }
}
