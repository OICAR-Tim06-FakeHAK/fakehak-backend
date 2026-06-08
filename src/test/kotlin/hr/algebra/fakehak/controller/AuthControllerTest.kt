package hr.algebra.fakehak.controller

import com.fasterxml.jackson.databind.ObjectMapper
import hr.algebra.fakehak.security.JwtAuthenticationFilter
import hr.algebra.fakehak.config.SecurityConfig
import org.springframework.context.annotation.Import
import hr.algebra.fakehak.dto.login.LoginRequestDto
import hr.algebra.fakehak.dto.login.LoginResponseDto
import hr.algebra.fakehak.exception.InvalidOperationException
import hr.algebra.fakehak.security.AppUserDetailsService
import hr.algebra.fakehak.security.JwtService
import hr.algebra.fakehak.service.AuthService
import org.junit.jupiter.api.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.whenever
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.http.MediaType
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.post

@Import(SecurityConfig::class, JwtAuthenticationFilter::class)
@WebMvcTest(AuthController::class)
class AuthControllerTest {

    @Autowired private lateinit var mockMvc: MockMvc
    private val objectMapper = ObjectMapper().findAndRegisterModules()

    @MockitoBean private lateinit var authService: AuthService
    @MockitoBean private lateinit var jwtService: JwtService
    @MockitoBean private lateinit var appUserDetailsService: AppUserDetailsService


    @Test
    fun `login - returns 200 and token on valid credentials`() {
        val request = LoginRequestDto(identifier = "admin1", password = "secret")
        val response = LoginResponseDto(token = "jwt-token", role = "ADMIN")

        whenever(authService.login(any())).thenReturn(response)

        mockMvc.post("/api/auth/login") {
            contentType = MediaType.APPLICATION_JSON
            content = objectMapper.writeValueAsString(request)
        }.andExpect {
            status { isOk() }
            jsonPath("$.token") { value("jwt-token") }
            jsonPath("$.role") { value("ADMIN") }
        }
    }

    @Test
    fun `login - returns 401 when credentials are invalid`() {
        whenever(authService.login(any())).thenThrow(InvalidOperationException("Invalid credentials"))

        mockMvc.post("/api/auth/login") {
            contentType = MediaType.APPLICATION_JSON
            content = objectMapper.writeValueAsString(
                LoginRequestDto(identifier = "bad", password = "wrong")
            )
        }.andExpect {
            status { isUnauthorized() }
        }
    }

    @Test
    fun `login - returns 400 when request body is missing required fields`() {
        mockMvc.post("/api/auth/login") {
            contentType = MediaType.APPLICATION_JSON
            content = """{}"""
        }.andExpect {
            status { isBadRequest() }
        }
    }

    @Test
    fun `login - returns role USER for regular user login`() {
        val response = LoginResponseDto(token = "user-token", role = "USER")
        whenever(authService.login(any())).thenReturn(response)

        mockMvc.post("/api/auth/login") {
            contentType = MediaType.APPLICATION_JSON
            content = objectMapper.writeValueAsString(
                LoginRequestDto(identifier = "user@example.com", password = "secret")
            )
        }.andExpect {
            status { isOk() }
            jsonPath("$.role") { value("USER") }
        }
    }
}
