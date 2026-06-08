package hr.algebra.fakehak.service

import hr.algebra.fakehak.dto.cases.CaseAssignRequestDto
import hr.algebra.fakehak.dto.cases.CaseCreateRequestDto
import hr.algebra.fakehak.dto.cases.CaseUpdateLocationRequestDto
import hr.algebra.fakehak.dto.cases.CaseUpdateStatusRequestDto
import hr.algebra.fakehak.enum.CaseStatus
import hr.algebra.fakehak.exception.ResourceNotFoundException
import hr.algebra.fakehak.model.Case
import hr.algebra.fakehak.model.Employee
import hr.algebra.fakehak.model.User
import hr.algebra.fakehak.model.Vehicle
import hr.algebra.fakehak.repository.CaseRepository
import hr.algebra.fakehak.repository.EmployeeRepository
import hr.algebra.fakehak.repository.UserRepository
import hr.algebra.fakehak.repository.VehicleRepository
import hr.algebra.fakehak.service.impl.CaseServiceImpl
import hr.algebra.fakehak.enum.EmployeeRole
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.InjectMocks
import org.mockito.Mock
import org.mockito.junit.jupiter.MockitoExtension
import org.mockito.kotlin.any
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import java.time.LocalDate
import java.util.Optional

@ExtendWith(MockitoExtension::class)
class CaseServiceImplTest {

    @Mock private lateinit var caseRepository: CaseRepository
    @Mock private lateinit var userRepository: UserRepository
    @Mock private lateinit var vehicleRepository: VehicleRepository
    @Mock private lateinit var employeeRepository: EmployeeRepository
    @InjectMocks private lateinit var caseService: CaseServiceImpl


    private fun makeUser() = User(
        firstName = "Ivan", lastName = "Horvat",
        phoneNumber = "0911111111", email = "ivan@test.com", password = "hashed"
    )

    private fun makeVehicle(user: User) = Vehicle(
        brand = "Toyota", model = "Corolla",
        vin = "VIN123456789", registrationPlate = "ZG-111-AA",
        firstRegistrationDate = LocalDate.of(2020, 1, 1), user = user
    )

    private fun makeEmployee() = Employee(
        username = "dispatcher1", password = "hashed",
        firstName = "Ana", lastName = "Kovač", role = EmployeeRole.DISPATCHER
    )

    private fun makeCase(user: User, vehicle: Vehicle) = Case(
        user = user, vehicle = vehicle,
        latitude = 45.8150, longitude = 15.9819
    )


    @Test
    fun `create - success when user and vehicle exist`() {
        val user = makeUser()
        val vehicle = makeVehicle(user)
        val request = CaseCreateRequestDto(
            userId = 1L, vehicleId = 1L,
            latitude = 45.8150, longitude = 15.9819,
            description = "Engine failure"
        )

        whenever(userRepository.findById(1L)).thenReturn(Optional.of(user))
        whenever(vehicleRepository.findById(1L)).thenReturn(Optional.of(vehicle))
        whenever(caseRepository.save(any())).thenAnswer { it.arguments[0] as Case }

        val result = caseService.create(request)

        assertThat(result.latitude).isEqualTo(45.8150)
        assertThat(result.longitude).isEqualTo(15.9819)
        assertThat(result.description).isEqualTo("Engine failure")
        assertThat(result.status).isEqualTo(CaseStatus.ACTIVE)
        verify(caseRepository).save(any())
    }

    @Test
    fun `create - throws ResourceNotFoundException when user does not exist`() {
        val request = CaseCreateRequestDto(
            userId = 99L, vehicleId = 1L,
            latitude = 45.0, longitude = 15.0
        )
        whenever(userRepository.findById(99L)).thenReturn(Optional.empty())

        assertThrows<ResourceNotFoundException> { caseService.create(request) }
    }

    @Test
    fun `create - throws ResourceNotFoundException when vehicle does not exist`() {
        val user = makeUser()
        val request = CaseCreateRequestDto(
            userId = 1L, vehicleId = 99L,
            latitude = 45.0, longitude = 15.0
        )

        whenever(userRepository.findById(1L)).thenReturn(Optional.of(user))
        whenever(vehicleRepository.findById(99L)).thenReturn(Optional.empty())

        assertThrows<ResourceNotFoundException> { caseService.create(request) }
    }

    @Test
    fun `create - new case has ACTIVE status by default`() {
        val user = makeUser()
        val vehicle = makeVehicle(user)
        val request = CaseCreateRequestDto(userId = 1L, vehicleId = 1L, latitude = 45.0, longitude = 15.0)

        whenever(userRepository.findById(1L)).thenReturn(Optional.of(user))
        whenever(vehicleRepository.findById(1L)).thenReturn(Optional.of(vehicle))
        whenever(caseRepository.save(any())).thenAnswer { it.arguments[0] as Case }

        val result = caseService.create(request)

        assertThat(result.status).isEqualTo(CaseStatus.ACTIVE)
    }


    @Test
    fun `getById - returns case DTO when found`() {
        val user = makeUser()
        val towCase = makeCase(user, makeVehicle(user))

        whenever(caseRepository.findById(1L)).thenReturn(Optional.of(towCase))

        val result = caseService.getById(1L)

        assertThat(result.latitude).isEqualTo(towCase.latitude)
        assertThat(result.status).isEqualTo(CaseStatus.ACTIVE)
    }

    @Test
    fun `getById - throws ResourceNotFoundException when case does not exist`() {
        whenever(caseRepository.findById(99L)).thenReturn(Optional.empty())

        assertThrows<ResourceNotFoundException> { caseService.getById(99L) }
    }

    @Test
    fun `getAll - returns all cases as summaries`() {
        val user = makeUser()
        val vehicle = makeVehicle(user)
        val cases = listOf(makeCase(user, vehicle), makeCase(user, vehicle))

        whenever(caseRepository.findAll()).thenReturn(cases)

        assertThat(caseService.getAll()).hasSize(2)
    }


    @Test
    fun `getByStatus - returns only cases with matching status`() {
        val user = makeUser()
        val vehicle = makeVehicle(user)
        val resolved = makeCase(user, vehicle).apply { status = CaseStatus.RESOLVED }

        whenever(caseRepository.findAllByStatus(CaseStatus.RESOLVED)).thenReturn(listOf(resolved))

        val result = caseService.getByStatus(CaseStatus.RESOLVED)

        assertThat(result).hasSize(1)
        assertThat(result.first().status).isEqualTo(CaseStatus.RESOLVED)
    }


    @Test
    fun `getActiveCases - returns ACTIVE and IN_PROGRESS cases`() {
        val user = makeUser()
        val vehicle = makeVehicle(user)
        val active = makeCase(user, vehicle)
        val inProgress = makeCase(user, vehicle).apply { status = CaseStatus.IN_PROGRESS }

        whenever(
            caseRepository.findAllByStatusIn(listOf(CaseStatus.ACTIVE, CaseStatus.IN_PROGRESS))
        ).thenReturn(listOf(active, inProgress))

        val result = caseService.getActiveCases()

        assertThat(result).hasSize(2)
        assertThat(result.map { it.status }).containsExactlyInAnyOrder(CaseStatus.ACTIVE, CaseStatus.IN_PROGRESS)
    }


    @Test
    fun `getByUserId - returns cases for the given user`() {
        val user = makeUser()
        val vehicle = makeVehicle(user)
        whenever(caseRepository.findAllByUserId(5L)).thenReturn(listOf(makeCase(user, vehicle)))

        assertThat(caseService.getByUserId(5L)).hasSize(1)
    }


    @Test
    fun `updateStatus - updates case status and saves`() {
        val user = makeUser()
        val towCase = makeCase(user, makeVehicle(user))
        val request = CaseUpdateStatusRequestDto(status = CaseStatus.RESOLVED)

        whenever(caseRepository.findById(1L)).thenReturn(Optional.of(towCase))
        whenever(caseRepository.save(any())).thenAnswer { it.arguments[0] as Case }

        val result = caseService.updateStatus(1L, request)

        assertThat(result.status).isEqualTo(CaseStatus.RESOLVED)
        verify(caseRepository).save(towCase)
    }

    @Test
    fun `updateStatus - throws ResourceNotFoundException when case not found`() {
        whenever(caseRepository.findById(99L)).thenReturn(Optional.empty())

        assertThrows<ResourceNotFoundException> {
            caseService.updateStatus(99L, CaseUpdateStatusRequestDto(CaseStatus.CLOSED))
        }
    }


    @Test
    fun `assignEmployee - assigns employee to case`() {
        val user = makeUser()
        val towCase = makeCase(user, makeVehicle(user))
        val employee = makeEmployee()
        val request = CaseAssignRequestDto(employeeId = 1L)

        whenever(caseRepository.findById(1L)).thenReturn(Optional.of(towCase))
        whenever(employeeRepository.findById(1L)).thenReturn(Optional.of(employee))
        whenever(caseRepository.save(any())).thenAnswer { it.arguments[0] as Case }

        val result = caseService.assignEmployee(1L, request)

        assertThat(result.assignedEmployee).isNotNull
        assertThat(result.assignedEmployee!!.username).isEqualTo(employee.username)
    }

    @Test
    fun `assignEmployee - throws ResourceNotFoundException when employee not found`() {
        val user = makeUser()
        val towCase = makeCase(user, makeVehicle(user))

        whenever(caseRepository.findById(1L)).thenReturn(Optional.of(towCase))
        whenever(employeeRepository.findById(99L)).thenReturn(Optional.empty())

        assertThrows<ResourceNotFoundException> {
            caseService.assignEmployee(1L, CaseAssignRequestDto(employeeId = 99L))
        }
    }


    @Test
    fun `updateLocation - updates lat and lon on case`() {
        val user = makeUser()
        val towCase = makeCase(user, makeVehicle(user))
        val request = CaseUpdateLocationRequestDto(latitude = 46.0, longitude = 16.0)

        whenever(caseRepository.findById(1L)).thenReturn(Optional.of(towCase))
        whenever(caseRepository.save(any())).thenAnswer { it.arguments[0] as Case }

        val result = caseService.updateLocation(1L, request)

        assertThat(result.latitude).isEqualTo(46.0)
        assertThat(result.longitude).isEqualTo(16.0)
    }
}
