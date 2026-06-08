package hr.algebra.fakehak.controller

import com.fasterxml.jackson.databind.ObjectMapper
import hr.algebra.fakehak.security.JwtAuthenticationFilter
import hr.algebra.fakehak.config.SecurityConfig
import org.springframework.context.annotation.Import
import hr.algebra.fakehak.dto.cases.CaseAssignRequestDto
import hr.algebra.fakehak.dto.cases.CaseCreateRequestDto
import hr.algebra.fakehak.dto.cases.CaseResponseDto
import hr.algebra.fakehak.dto.cases.CaseSummaryResponseDto
import hr.algebra.fakehak.dto.cases.CaseUpdateLocationRequestDto
import hr.algebra.fakehak.dto.cases.CaseUpdateStatusRequestDto
import hr.algebra.fakehak.dto.employee.EmployeeResponseDto
import hr.algebra.fakehak.dto.user.UserSummaryResponseDto
import hr.algebra.fakehak.dto.vehicle.VehicleResponseDto
import hr.algebra.fakehak.enum.AccountStatus
import hr.algebra.fakehak.enum.CaseStatus
import hr.algebra.fakehak.enum.EmployeeRole
import hr.algebra.fakehak.exception.ResourceNotFoundException
import hr.algebra.fakehak.security.AppUserDetailsService
import hr.algebra.fakehak.security.JwtService
import hr.algebra.fakehak.service.CaseService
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
import org.springframework.test.web.servlet.patch
import org.springframework.test.web.servlet.post
import java.time.LocalDate
import java.time.LocalDateTime

@Import(SecurityConfig::class, JwtAuthenticationFilter::class)
@WebMvcTest(CaseController::class)
class CaseControllerTest {

    @Autowired private lateinit var mockMvc: MockMvc
    private val objectMapper = ObjectMapper().findAndRegisterModules()

    @MockitoBean private lateinit var caseService: CaseService
    @MockitoBean private lateinit var jwtService: JwtService
    @MockitoBean private lateinit var appUserDetailsService: AppUserDetailsService

    private fun makeCaseResponse(id: Long = 1L, status: CaseStatus = CaseStatus.ACTIVE) = CaseResponseDto(
        id = id,
        user = UserSummaryResponseDto(1L, "Ivan", "Horvat", "091", "i@t.com", AccountStatus.ACTIVE),
        vehicle = VehicleResponseDto(1L, "Toyota", "Corolla", "VIN1", "ZG-A", LocalDate.now(), LocalDateTime.now()),
        latitude = 45.8, longitude = 15.9,
        description = null, status = status,
        assignedEmployee = null, notes = emptyList(),
        createdAt = LocalDateTime.now(), updatedAt = LocalDateTime.now()
    )

    private fun makeSummary(id: Long = 1L) = CaseSummaryResponseDto(
        id = id,
        userName = "Ivan Horvat",
        vehicleInfo = "Toyota Corolla (ZG-A)",
        latitude = 45.8, longitude = 15.9,
        status = CaseStatus.ACTIVE,
        assignedEmployeeName = null,
        createdAt = LocalDateTime.now()
    )


    @Test
    @WithMockUser(roles = ["USER"])
    fun `create - returns 201 when authenticated`() {
        whenever(caseService.create(any())).thenReturn(makeCaseResponse())

        mockMvc.post("/api/cases") {
            contentType = MediaType.APPLICATION_JSON
            content = objectMapper.writeValueAsString(
                CaseCreateRequestDto(userId = 1L, vehicleId = 1L, latitude = 45.8, longitude = 15.9)
            )
        }.andExpect {
            status { isCreated() }
            jsonPath("$.status") { value("ACTIVE") }
        }
    }

    @Test
    fun `create - returns 401 when not authenticated`() {
        mockMvc.post("/api/cases") {
            contentType = MediaType.APPLICATION_JSON
            content = objectMapper.writeValueAsString(
                CaseCreateRequestDto(userId = 1L, vehicleId = 1L, latitude = 45.8, longitude = 15.9)
            )
        }.andExpect {
            status { isUnauthorized() }
        }
    }

    @Test
    @WithMockUser(roles = ["DISPATCHER"])
    fun `getById - returns 200 for DISPATCHER`() {
        whenever(caseService.getById(1L)).thenReturn(makeCaseResponse())

        mockMvc.get("/api/cases/1").andExpect {
            status { isOk() }
            jsonPath("$.id") { value(1) }
        }
    }

    @Test
    @WithMockUser(roles = ["ADMIN"])
    fun `getById - returns 200 for ADMIN`() {
        whenever(caseService.getById(1L)).thenReturn(makeCaseResponse())

        mockMvc.get("/api/cases/1").andExpect {
            status { isOk() }
        }
    }

    @Test
    @WithMockUser(roles = ["USER"])
    fun `getById - returns 403 for USER role`() {
        mockMvc.get("/api/cases/1").andExpect {
            status { isForbidden() }
        }
    }

    @Test
    @WithMockUser(roles = ["DISPATCHER"])
    fun `getById - returns 404 when case not found`() {
        whenever(caseService.getById(99L)).thenThrow(ResourceNotFoundException("Case not found"))

        mockMvc.get("/api/cases/99").andExpect {
            status { isNotFound() }
        }
    }


    @Test
    @WithMockUser(roles = ["DISPATCHER"])
    fun `getAll - returns 200 and list for DISPATCHER`() {
        whenever(caseService.getAll()).thenReturn(listOf(makeSummary(1L), makeSummary(2L)))

        mockMvc.get("/api/cases").andExpect {
            status { isOk() }
            jsonPath("$.length()") { value(2) }
        }
    }

    @Test
    @WithMockUser(roles = ["USER"])
    fun `getAll - returns 403 for USER role`() {
        mockMvc.get("/api/cases").andExpect {
            status { isForbidden() }
        }
    }


    @Test
    @WithMockUser(roles = ["DISPATCHER"])
    fun `getActiveCases - returns 200 with active and in-progress cases`() {
        whenever(caseService.getActiveCases()).thenReturn(listOf(makeSummary()))

        mockMvc.get("/api/cases/active").andExpect {
            status { isOk() }
        }
    }


    @Test
    @WithMockUser(roles = ["ADMIN"])
    fun `getByStatus - returns 200 filtered by status`() {
        whenever(caseService.getByStatus(CaseStatus.RESOLVED)).thenReturn(emptyList())

        mockMvc.get("/api/cases/status/RESOLVED").andExpect {
            status { isOk() }
        }
    }


    @Test
    @WithMockUser(roles = ["USER"])
    fun `getByUserId - returns 200 for USER role`() {
        whenever(caseService.getByUserId(1L)).thenReturn(listOf(makeSummary()))

        mockMvc.get("/api/cases/user/1").andExpect {
            status { isOk() }
        }
    }


    @Test
    @WithMockUser(roles = ["DISPATCHER"])
    fun `updateStatus - returns 200 for DISPATCHER`() {
        whenever(caseService.updateStatus(eq(1L), any())).thenReturn(makeCaseResponse(status = CaseStatus.RESOLVED))

        mockMvc.patch("/api/cases/1/status") {
            contentType = MediaType.APPLICATION_JSON
            content = objectMapper.writeValueAsString(CaseUpdateStatusRequestDto(CaseStatus.RESOLVED))
        }.andExpect {
            status { isOk() }
            jsonPath("$.status") { value("RESOLVED") }
        }
    }

    @Test
    @WithMockUser(roles = ["USER"])
    fun `updateStatus - returns 403 for USER role`() {
        mockMvc.patch("/api/cases/1/status") {
            contentType = MediaType.APPLICATION_JSON
            content = objectMapper.writeValueAsString(CaseUpdateStatusRequestDto(CaseStatus.RESOLVED))
        }.andExpect {
            status { isForbidden() }
        }
    }

    @Test
    @WithMockUser(roles = ["ADMIN"])
    fun `assignEmployee - returns 200 for ADMIN`() {
        val response = makeCaseResponse().copy(
            assignedEmployee = EmployeeResponseDto(1L, "disp1", "Ana", "K", EmployeeRole.DISPATCHER, true, LocalDateTime.now())
        )
        whenever(caseService.assignEmployee(eq(1L), any())).thenReturn(response)

        mockMvc.patch("/api/cases/1/assign") {
            contentType = MediaType.APPLICATION_JSON
            content = objectMapper.writeValueAsString(CaseAssignRequestDto(employeeId = 1L))
        }.andExpect {
            status { isOk() }
            jsonPath("$.assignedEmployee.username") { value("disp1") }
        }
    }


    @Test
    @WithMockUser(roles = ["USER"])
    fun `updateLocation - returns 200 for USER role`() {
        whenever(caseService.updateLocation(eq(1L), any())).thenReturn(makeCaseResponse())

        mockMvc.patch("/api/cases/1/location") {
            contentType = MediaType.APPLICATION_JSON
            content = objectMapper.writeValueAsString(CaseUpdateLocationRequestDto(46.0, 16.0))
        }.andExpect {
            status { isOk() }
        }
    }
}
