package hr.algebra.fakehak.controller

import com.fasterxml.jackson.databind.ObjectMapper
import hr.algebra.fakehak.security.JwtAuthenticationFilter
import hr.algebra.fakehak.config.SecurityConfig
import org.springframework.context.annotation.Import
import hr.algebra.fakehak.dto.employee.EmployeeCreateRequestDto
import hr.algebra.fakehak.dto.employee.EmployeeResponseDto
import hr.algebra.fakehak.dto.employee.EmployeeUpdateRequestDto
import hr.algebra.fakehak.enum.EmployeeRole
import hr.algebra.fakehak.exception.DuplicateResourceException
import hr.algebra.fakehak.exception.ResourceNotFoundException
import hr.algebra.fakehak.security.AppUserDetailsService
import hr.algebra.fakehak.security.JwtService
import hr.algebra.fakehak.service.EmployeeService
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
@WebMvcTest(EmployeeController::class)
class EmployeeControllerTest {

    @Autowired private lateinit var mockMvc: MockMvc
    private val objectMapper = ObjectMapper().findAndRegisterModules()

    @MockitoBean private lateinit var employeeService: EmployeeService
    @MockitoBean private lateinit var jwtService: JwtService
    @MockitoBean private lateinit var appUserDetailsService: AppUserDetailsService

    private fun makeResponse(id: Long = 1L, username: String = "disp1") = EmployeeResponseDto(
        id = id, username = username,
        firstName = "Ana", lastName = "Kovač",
        role = EmployeeRole.DISPATCHER, active = true,
        createdAt = LocalDateTime.now()
    )


    @Test
    @WithMockUser(roles = ["ADMIN"])
    fun `create - returns 201 for ADMIN`() {
        whenever(employeeService.create(any())).thenReturn(makeResponse())

        mockMvc.post("/api/employees") {
            contentType = MediaType.APPLICATION_JSON
            content = objectMapper.writeValueAsString(
                EmployeeCreateRequestDto("disp1", "pass123", "Ana", "Kovač", EmployeeRole.DISPATCHER)
            )
        }.andExpect {
            status { isCreated() }
            jsonPath("$.username") { value("disp1") }
        }
    }

    @Test
    @WithMockUser(roles = ["DISPATCHER"])
    fun `create - returns 403 for DISPATCHER role`() {
        mockMvc.post("/api/employees") {
            contentType = MediaType.APPLICATION_JSON
            content = objectMapper.writeValueAsString(
                EmployeeCreateRequestDto("disp2", "pass123", "Pero", "P", EmployeeRole.DISPATCHER)
            )
        }.andExpect {
            status { isForbidden() }
        }
    }

    @Test
    @WithMockUser(roles = ["USER"])
    fun `create - returns 403 for USER role`() {
        mockMvc.post("/api/employees") {
            contentType = MediaType.APPLICATION_JSON
            content = objectMapper.writeValueAsString(
                EmployeeCreateRequestDto("disp3", "pass123", "Pero", "P", EmployeeRole.DISPATCHER)
            )
        }.andExpect {
            status { isForbidden() }
        }
    }

    @Test
    @WithMockUser(roles = ["ADMIN"])
    fun `create - returns 409 when username already taken`() {
        whenever(employeeService.create(any())).thenThrow(DuplicateResourceException("Username taken"))

        mockMvc.post("/api/employees") {
            contentType = MediaType.APPLICATION_JSON
            content = objectMapper.writeValueAsString(
                EmployeeCreateRequestDto("dup", "pass123", "X", "Y", EmployeeRole.DISPATCHER)
            )
        }.andExpect {
            status { isConflict() }
        }
    }

    @Test
    @WithMockUser(roles = ["ADMIN"])
    fun `create - returns 400 when username is too short`() {
        mockMvc.post("/api/employees") {
            contentType = MediaType.APPLICATION_JSON
            content = objectMapper.writeValueAsString(
                EmployeeCreateRequestDto("ab", "pass123", "X", "Y", EmployeeRole.DISPATCHER)
            )
        }.andExpect {
            status { isBadRequest() }
        }
    }


    @Test
    @WithMockUser(roles = ["ADMIN"])
    fun `getById - returns 200 for ADMIN`() {
        whenever(employeeService.getById(1L)).thenReturn(makeResponse())

        mockMvc.get("/api/employees/1").andExpect {
            status { isOk() }
            jsonPath("$.username") { value("disp1") }
        }
    }

    @Test
    @WithMockUser(roles = ["DISPATCHER"])
    fun `getById - returns 403 for DISPATCHER role`() {
        mockMvc.get("/api/employees/1").andExpect {
            status { isForbidden() }
        }
    }

    @Test
    @WithMockUser(roles = ["USER"])
    fun `getById - returns 403 for USER role`() {
        mockMvc.get("/api/employees/1").andExpect {
            status { isForbidden() }
        }
    }

    @Test
    @WithMockUser(roles = ["ADMIN"])
    fun `getById - returns 404 when not found`() {
        whenever(employeeService.getById(99L)).thenThrow(ResourceNotFoundException("Employee not found"))

        mockMvc.get("/api/employees/99").andExpect {
            status { isNotFound() }
        }
    }


    @Test
    @WithMockUser(roles = ["ADMIN"])
    fun `getAll - returns 200 for ADMIN`() {
        whenever(employeeService.getAll()).thenReturn(listOf(makeResponse(1L), makeResponse(2L, "admin1")))

        mockMvc.get("/api/employees").andExpect {
            status { isOk() }
            jsonPath("$.length()") { value(2) }
        }
    }

    @Test
    @WithMockUser(roles = ["DISPATCHER"])
    fun `getAll - returns 403 for DISPATCHER role`() {
        mockMvc.get("/api/employees").andExpect {
            status { isForbidden() }
        }
    }


    @Test
    @WithMockUser(roles = ["ADMIN"])
    fun `update - returns 200 for ADMIN`() {
        whenever(employeeService.update(eq(1L), any())).thenReturn(makeResponse())

        mockMvc.put("/api/employees/1") {
            contentType = MediaType.APPLICATION_JSON
            content = objectMapper.writeValueAsString(EmployeeUpdateRequestDto(firstName = "Novi"))
        }.andExpect {
            status { isOk() }
        }
    }

    @Test
    @WithMockUser(roles = ["DISPATCHER"])
    fun `update - returns 403 for DISPATCHER role`() {
        mockMvc.put("/api/employees/1") {
            contentType = MediaType.APPLICATION_JSON
            content = objectMapper.writeValueAsString(EmployeeUpdateRequestDto(firstName = "Novi"))
        }.andExpect {
            status { isForbidden() }
        }
    }


    @Test
    @WithMockUser(roles = ["ADMIN"])
    fun `delete - returns 204 for ADMIN (soft delete)`() {
        mockMvc.delete("/api/employees/1").andExpect {
            status { isNoContent() }
        }
    }

    @Test
    @WithMockUser(roles = ["DISPATCHER"])
    fun `delete - returns 403 for DISPATCHER role`() {
        mockMvc.delete("/api/employees/1").andExpect {
            status { isForbidden() }
        }
    }

    @Test
    fun `delete - returns 401 when not authenticated`() {
        mockMvc.delete("/api/employees/1").andExpect {
            status { isUnauthorized() }
        }
    }
}
