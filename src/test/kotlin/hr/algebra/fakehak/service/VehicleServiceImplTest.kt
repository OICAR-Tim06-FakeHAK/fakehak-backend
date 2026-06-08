package hr.algebra.fakehak.service

import hr.algebra.fakehak.dto.vehicle.VehicleCreateRequestDto
import hr.algebra.fakehak.dto.vehicle.VehicleUpdateRequestDto
import hr.algebra.fakehak.exception.DuplicateResourceException
import hr.algebra.fakehak.exception.InvalidOperationException
import hr.algebra.fakehak.exception.ResourceNotFoundException
import hr.algebra.fakehak.model.User
import hr.algebra.fakehak.model.Vehicle
import hr.algebra.fakehak.repository.UserRepository
import hr.algebra.fakehak.repository.VehicleRepository
import hr.algebra.fakehak.service.impl.VehicleServiceImpl
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.InjectMocks
import org.mockito.Mock
import org.mockito.junit.jupiter.MockitoExtension
import org.mockito.kotlin.any
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import java.time.LocalDate
import java.util.Optional

@ExtendWith(MockitoExtension::class)
class VehicleServiceImplTest {

    @Mock private lateinit var vehicleRepository: VehicleRepository
    @Mock private lateinit var userRepository: UserRepository
    @InjectMocks private lateinit var vehicleService: VehicleServiceImpl


    private fun makeUser() = User(
        firstName = "Ivan", lastName = "Horvat",
        phoneNumber = "091111", email = "ivan@test.com", password = "hashed"
    )

    private fun makeVehicle(user: User) = Vehicle(
        brand = "Toyota", model = "Corolla",
        vin = "VINABCDE123456789", registrationPlate = "ZG-001-AA",
        firstRegistrationDate = LocalDate.of(2020, 6, 1), user = user
    )

    private fun createRequest(vin: String = "VINABCDE123456789") = VehicleCreateRequestDto(
        brand = "Toyota", model = "Corolla", vin = vin,
        registrationPlate = "ZG-001-AA",
        firstRegistrationDate = LocalDate.of(2020, 6, 1)
    )


    @Test
    fun `addVehicle - success when user exists and VIN is unique`() {
        val user = makeUser()
        val request = createRequest()

        whenever(userRepository.findById(1L)).thenReturn(Optional.of(user))
        whenever(vehicleRepository.existsByVin(request.vin)).thenReturn(false)
        whenever(vehicleRepository.save(any())).thenAnswer { it.arguments[0] as Vehicle }

        val result = vehicleService.addVehicle(1L, request)

        assertThat(result.vin).isEqualTo(request.vin)
        assertThat(result.brand).isEqualTo("Toyota")
        verify(vehicleRepository).save(any())
    }

    @Test
    fun `addVehicle - throws ResourceNotFoundException when user does not exist`() {
        whenever(userRepository.findById(99L)).thenReturn(Optional.empty())

        assertThrows<ResourceNotFoundException> {
            vehicleService.addVehicle(99L, createRequest())
        }

        verify(vehicleRepository, never()).save(any())
    }

    @Test
    fun `addVehicle - throws DuplicateResourceException when VIN already exists`() {
        val user = makeUser()

        whenever(userRepository.findById(1L)).thenReturn(Optional.of(user))
        whenever(vehicleRepository.existsByVin(any())).thenReturn(true)

        assertThrows<DuplicateResourceException> {
            vehicleService.addVehicle(1L, createRequest())
        }

        verify(vehicleRepository, never()).save(any())
    }


    @Test
    fun `getByUserId - returns all vehicles for the user`() {
        val user = makeUser()
        val vehicles = listOf(makeVehicle(user), makeVehicle(user))

        whenever(vehicleRepository.findAllByUserId(1L)).thenReturn(vehicles)

        assertThat(vehicleService.getByUserId(1L)).hasSize(2)
    }


    @Test
    fun `getById - returns vehicle when it belongs to the user`() {
        val user = makeUser()
        val vehicle = makeVehicle(user)

        whenever(vehicleRepository.findById(10L)).thenReturn(Optional.of(vehicle))

        val result = vehicleService.getById(userId = 0L, vehicleId = 10L)

        assertThat(result.vin).isEqualTo(vehicle.vin)
    }

    @Test
    fun `getById - throws InvalidOperationException when vehicle belongs to different user`() {
        val user = makeUser()
        val vehicle = makeVehicle(user)

        whenever(vehicleRepository.findById(10L)).thenReturn(Optional.of(vehicle))

        assertThrows<InvalidOperationException> {
            vehicleService.getById(userId = 99L, vehicleId = 10L)
        }
    }

    @Test
    fun `getById - throws ResourceNotFoundException when vehicle does not exist`() {
        whenever(vehicleRepository.findById(99L)).thenReturn(Optional.empty())

        assertThrows<ResourceNotFoundException> {
            vehicleService.getById(userId = 0L, vehicleId = 99L)
        }
    }


    @Test
    fun `update - updates mutable fields`() {
        val user = makeUser()
        val vehicle = makeVehicle(user)
        val request = VehicleUpdateRequestDto(
            brand = "Honda",
            model = "Civic",
            registrationPlate = "ZG-999-ZZ",
            firstRegistrationDate = LocalDate.of(2022, 3, 15)
        )

        whenever(vehicleRepository.findById(10L)).thenReturn(Optional.of(vehicle))
        whenever(vehicleRepository.save(any())).thenAnswer { it.arguments[0] as Vehicle }

        val result = vehicleService.update(userId = 0L, vehicleId = 10L, request = request)

        assertThat(result.brand).isEqualTo("Honda")
        assertThat(result.model).isEqualTo("Civic")
        assertThat(result.registrationPlate).isEqualTo("ZG-999-ZZ")
    }

    @Test
    fun `update - throws InvalidOperationException when vehicle belongs to different user`() {
        val user = makeUser()
        val vehicle = makeVehicle(user)

        whenever(vehicleRepository.findById(10L)).thenReturn(Optional.of(vehicle))

        assertThrows<InvalidOperationException> {
            vehicleService.update(userId = 99L, vehicleId = 10L, request = VehicleUpdateRequestDto())
        }
    }


    @Test
    fun `delete - removes vehicle when user is the owner`() {
        val user = makeUser()
        val vehicle = makeVehicle(user)

        whenever(vehicleRepository.findById(10L)).thenReturn(Optional.of(vehicle))

        vehicleService.delete(userId = 0L, vehicleId = 10L)

        verify(vehicleRepository).delete(vehicle)
    }

    @Test
    fun `delete - throws InvalidOperationException when vehicle belongs to different user`() {
        val user = makeUser()
        val vehicle = makeVehicle(user)

        whenever(vehicleRepository.findById(10L)).thenReturn(Optional.of(vehicle))

        assertThrows<InvalidOperationException> {
            vehicleService.delete(userId = 99L, vehicleId = 10L)
        }

        verify(vehicleRepository, never()).delete(any())
    }
}
