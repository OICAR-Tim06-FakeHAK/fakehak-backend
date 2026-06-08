package hr.algebra.fakehak.controller

import com.fasterxml.jackson.databind.ObjectMapper
import hr.algebra.fakehak.security.JwtAuthenticationFilter
import hr.algebra.fakehak.config.SecurityConfig
import org.springframework.context.annotation.Import
import hr.algebra.fakehak.dto.vehicle.VehicleCreateRequestDto
import hr.algebra.fakehak.dto.vehicle.VehicleResponseDto
import hr.algebra.fakehak.dto.vehicle.VehicleUpdateRequestDto
import hr.algebra.fakehak.exception.DuplicateResourceException
import hr.algebra.fakehak.exception.InvalidOperationException
import hr.algebra.fakehak.exception.ResourceNotFoundException
import hr.algebra.fakehak.security.AppUserDetailsService
import hr.algebra.fakehak.security.JwtService
import hr.algebra.fakehak.service.VehicleService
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
import java.time.LocalDate
import java.time.LocalDateTime

@Import(SecurityConfig::class, JwtAuthenticationFilter::class)
@WebMvcTest(VehicleController::class)
class VehicleControllerTest {

    @Autowired private lateinit var mockMvc: MockMvc
    private val objectMapper = ObjectMapper().findAndRegisterModules()

    @MockitoBean private lateinit var vehicleService: VehicleService
    @MockitoBean private lateinit var jwtService: JwtService
    @MockitoBean private lateinit var appUserDetailsService: AppUserDetailsService

    private val validVin = "VINABCDE123456789"

    private fun makeVehicleResponse(id: Long = 1L) = VehicleResponseDto(
        id = id, brand = "Toyota", model = "Corolla",
        vin = validVin, registrationPlate = "ZG-001-AA",
        firstRegistrationDate = LocalDate.of(2020, 1, 1),
        createdAt = LocalDateTime.now()
    )

    private fun createRequest(vin: String = validVin) = VehicleCreateRequestDto(
        brand = "Toyota", model = "Corolla", vin = vin,
        registrationPlate = "ZG-001-AA",
        firstRegistrationDate = LocalDate.of(2020, 1, 1)
    )


    @Test
    @WithMockUser(roles = ["USER"])
    fun `addVehicle - returns 201 when user exists and VIN is unique`() {
        whenever(vehicleService.addVehicle(eq(1L), any())).thenReturn(makeVehicleResponse())

        mockMvc.post("/api/users/1/vehicles") {
            contentType = MediaType.APPLICATION_JSON
            content = objectMapper.writeValueAsString(createRequest())
        }.andExpect {
            status { isCreated() }
            jsonPath("$.vin") { value(validVin) }
        }
    }

    @Test
    fun `addVehicle - returns 401 when not authenticated`() {
        mockMvc.post("/api/users/1/vehicles") {
            contentType = MediaType.APPLICATION_JSON
            content = objectMapper.writeValueAsString(createRequest())
        }.andExpect {
            status { isUnauthorized() }
        }
    }

    @Test
    @WithMockUser(roles = ["USER"])
    fun `addVehicle - returns 400 when VIN is not exactly 17 characters`() {
        mockMvc.post("/api/users/1/vehicles") {
            contentType = MediaType.APPLICATION_JSON
            content = objectMapper.writeValueAsString(createRequest(vin = "TOOSHORT"))
        }.andExpect {
            status { isBadRequest() }
        }
    }

    @Test
    @WithMockUser(roles = ["USER"])
    fun `addVehicle - returns 404 when user does not exist`() {
        whenever(vehicleService.addVehicle(eq(99L), any()))
            .thenThrow(ResourceNotFoundException("User not found"))

        mockMvc.post("/api/users/99/vehicles") {
            contentType = MediaType.APPLICATION_JSON
            content = objectMapper.writeValueAsString(createRequest())
        }.andExpect {
            status { isNotFound() }
        }
    }

    @Test
    @WithMockUser(roles = ["USER"])
    fun `addVehicle - returns 409 when VIN already exists`() {
        whenever(vehicleService.addVehicle(eq(1L), any()))
            .thenThrow(DuplicateResourceException("VIN already exists"))

        mockMvc.post("/api/users/1/vehicles") {
            contentType = MediaType.APPLICATION_JSON
            content = objectMapper.writeValueAsString(createRequest())
        }.andExpect {
            status { isConflict() }
        }
    }


    @Test
    @WithMockUser(roles = ["USER"])
    fun `getByUserId - returns 200 and list`() {
        whenever(vehicleService.getByUserId(1L)).thenReturn(listOf(makeVehicleResponse(), makeVehicleResponse(2L)))

        mockMvc.get("/api/users/1/vehicles").andExpect {
            status { isOk() }
            jsonPath("$.length()") { value(2) }
        }
    }


    @Test
    @WithMockUser(roles = ["USER"])
    fun `getById - returns 200 when vehicle belongs to user`() {
        whenever(vehicleService.getById(userId = 1L, vehicleId = 10L)).thenReturn(makeVehicleResponse(10L))

        mockMvc.get("/api/users/1/vehicles/10").andExpect {
            status { isOk() }
            jsonPath("$.id") { value(10) }
        }
    }

    @Test
    @WithMockUser(roles = ["USER"])
    fun `getById - returns 400 when vehicle belongs to different user`() {
        whenever(vehicleService.getById(userId = 1L, vehicleId = 10L))
            .thenThrow(InvalidOperationException("Vehicle does not belong to user"))

        mockMvc.get("/api/users/1/vehicles/10").andExpect {
            status { isBadRequest() }
        }
    }


    @Test
    @WithMockUser(roles = ["USER"])
    fun `update - returns 200 on successful update`() {
        whenever(vehicleService.update(eq(1L), eq(10L), any())).thenReturn(makeVehicleResponse(10L))

        mockMvc.put("/api/users/1/vehicles/10") {
            contentType = MediaType.APPLICATION_JSON
            content = objectMapper.writeValueAsString(VehicleUpdateRequestDto(brand = "Honda"))
        }.andExpect {
            status { isOk() }
        }
    }


    @Test
    @WithMockUser(roles = ["USER"])
    fun `delete - returns 204 on successful deletion`() {
        mockMvc.delete("/api/users/1/vehicles/10").andExpect {
            status { isNoContent() }
        }
    }

    @Test
    @WithMockUser(roles = ["USER"])
    fun `delete - returns 400 when vehicle belongs to different user`() {
        whenever(vehicleService.delete(userId = 1L, vehicleId = 10L))
            .thenThrow(InvalidOperationException("Vehicle does not belong to user"))

        mockMvc.delete("/api/users/1/vehicles/10").andExpect {
            status { isBadRequest() }
        }
    }
}
