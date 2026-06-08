package hr.algebra.fakehak.repository

import hr.algebra.fakehak.enum.CaseStatus
import hr.algebra.fakehak.enum.EmployeeRole
import hr.algebra.fakehak.model.Case
import hr.algebra.fakehak.model.Employee
import hr.algebra.fakehak.model.User
import hr.algebra.fakehak.model.Vehicle
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager
import java.time.LocalDate

@DataJpaTest
class CaseRepositoryTest {

    @Autowired private lateinit var caseRepository: CaseRepository
    @Autowired private lateinit var em: TestEntityManager

    private lateinit var userA: User
    private lateinit var userB: User
    private lateinit var vehicleA: Vehicle
    private lateinit var vehicleB: Vehicle
    private lateinit var employee: Employee

    @BeforeEach
    fun setUp() {
        userA = em.persist(
            User(firstName = "Ivan", lastName = "H", phoneNumber = "091", email = "a@test.com", password = "h")
        )
        userB = em.persist(
            User(firstName = "Marko", lastName = "M", phoneNumber = "092", email = "b@test.com", password = "h")
        )
        vehicleA = em.persist(
            Vehicle(brand = "Toyota", model = "Corolla", vin = "VIN-A", registrationPlate = "ZG-A",
                firstRegistrationDate = LocalDate.of(2020, 1, 1), user = userA)
        )
        vehicleB = em.persist(
            Vehicle(brand = "Honda", model = "Civic", vin = "VIN-B", registrationPlate = "ZG-B",
                firstRegistrationDate = LocalDate.of(2021, 1, 1), user = userB)
        )
        employee = em.persist(
            Employee(username = "disp1", password = "h", firstName = "Ana", lastName = "K",
                role = EmployeeRole.DISPATCHER)
        )
        em.flush()
    }

    private fun saveCase(
        user: User,
        vehicle: Vehicle,
        status: CaseStatus = CaseStatus.ACTIVE,
        assignedEmployee: Employee? = null
    ): Case = caseRepository.save(
        Case(
            user = user, vehicle = vehicle,
            latitude = 45.8, longitude = 15.9,
            status = status, assignedEmployee = assignedEmployee
        )
    )


    @Test
    fun `findAllByStatus - returns only cases with the given status`() {
        saveCase(userA, vehicleA, CaseStatus.ACTIVE)
        saveCase(userA, vehicleA, CaseStatus.RESOLVED)
        saveCase(userB, vehicleB, CaseStatus.ACTIVE)

        val result = caseRepository.findAllByStatus(CaseStatus.ACTIVE)

        assertThat(result).hasSize(2)
        assertThat(result.map { it.status }).containsOnly(CaseStatus.ACTIVE)
    }

    @Test
    fun `findAllByStatus - returns empty list when no cases match`() {
        saveCase(userA, vehicleA, CaseStatus.ACTIVE)

        assertThat(caseRepository.findAllByStatus(CaseStatus.CLOSED)).isEmpty()
    }

    @Test
    fun `findAllByStatusIn - returns cases matching any of the given statuses`() {
        saveCase(userA, vehicleA, CaseStatus.ACTIVE)
        saveCase(userA, vehicleA, CaseStatus.IN_PROGRESS)
        saveCase(userB, vehicleB, CaseStatus.RESOLVED)
        saveCase(userB, vehicleB, CaseStatus.CLOSED)

        val result = caseRepository.findAllByStatusIn(listOf(CaseStatus.ACTIVE, CaseStatus.IN_PROGRESS))

        assertThat(result).hasSize(2)
        assertThat(result.map { it.status }).containsExactlyInAnyOrder(CaseStatus.ACTIVE, CaseStatus.IN_PROGRESS)
    }

    @Test
    fun `findAllByStatusIn - returns empty list when no status matches`() {
        saveCase(userA, vehicleA, CaseStatus.RESOLVED)

        assertThat(caseRepository.findAllByStatusIn(listOf(CaseStatus.ACTIVE, CaseStatus.IN_PROGRESS))).isEmpty()
    }

    @Test
    fun `findAllByUserId - returns only cases belonging to the given user`() {
        saveCase(userA, vehicleA)
        saveCase(userA, vehicleA, CaseStatus.RESOLVED)
        saveCase(userB, vehicleB)

        val result = caseRepository.findAllByUserId(userA.id)

        assertThat(result).hasSize(2)
        assertThat(result.map { it.user.id }).containsOnly(userA.id)
    }

    @Test
    fun `findAllByUserId - returns empty list when user has no cases`() {
        assertThat(caseRepository.findAllByUserId(userA.id)).isEmpty()
    }


    @Test
    fun `findAllByAssignedEmployeeId - returns cases assigned to the given employee`() {
        saveCase(userA, vehicleA, assignedEmployee = employee)
        saveCase(userA, vehicleA, CaseStatus.IN_PROGRESS, assignedEmployee = employee)
        saveCase(userB, vehicleB)

        val result = caseRepository.findAllByAssignedEmployeeId(employee.id)

        assertThat(result).hasSize(2)
        assertThat(result.map { it.assignedEmployee?.id }).containsOnly(employee.id)
    }

    @Test
    fun `findAllByAssignedEmployeeId - returns empty list when employee has no assigned cases`() {
        saveCase(userA, vehicleA)

        assertThat(caseRepository.findAllByAssignedEmployeeId(employee.id)).isEmpty()
    }


    @Test
    fun `save - persists case with ACTIVE status by default`() {
        val saved = saveCase(userA, vehicleA)

        assertThat(saved.id).isGreaterThan(0L)
        assertThat(saved.status).isEqualTo(CaseStatus.ACTIVE)
    }
}
