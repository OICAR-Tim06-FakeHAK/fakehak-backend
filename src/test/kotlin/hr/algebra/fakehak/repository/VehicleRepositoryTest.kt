package hr.algebra.fakehak.repository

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
class VehicleRepositoryTest {

    @Autowired private lateinit var vehicleRepository: VehicleRepository
    @Autowired private lateinit var em: TestEntityManager

    private lateinit var userA: User
    private lateinit var userB: User

    @BeforeEach
    fun setUp() {
        userA = em.persist(
            User(
                firstName = "Ivan", lastName = "Horvat",
                phoneNumber = "091111", email = "ivan@test.com", password = "hashed"
            )
        )
        userB = em.persist(
            User(
                firstName = "Marko", lastName = "Marković",
                phoneNumber = "092222", email = "marko@test.com", password = "hashed"
            )
        )
        em.flush()
    }

    private fun saveVehicle(user: User, vin: String, plate: String = "ZG-001-AA"): Vehicle =
        vehicleRepository.save(
            Vehicle(
                brand = "Toyota", model = "Corolla",
                vin = vin, registrationPlate = plate,
                firstRegistrationDate = LocalDate.of(2020, 1, 1),
                user = user
            )
        )

    @Test
    fun `findAllByUserId - returns only vehicles belonging to the given user`() {
        saveVehicle(userA, "VIN-A-001", "ZG-001-AA")
        saveVehicle(userA, "VIN-A-002", "ZG-002-AA")
        saveVehicle(userB, "VIN-B-001", "ZG-003-AA")

        val result = vehicleRepository.findAllByUserId(userA.id)

        assertThat(result).hasSize(2)
        assertThat(result.map { it.vin }).containsExactlyInAnyOrder("VIN-A-001", "VIN-A-002")
    }

    @Test
    fun `findAllByUserId - returns empty list when user has no vehicles`() {
        assertThat(vehicleRepository.findAllByUserId(userA.id)).isEmpty()
    }


    @Test
    fun `existsByVin - returns true when VIN exists`() {
        saveVehicle(userA, "UNIQUEVIN123")

        assertThat(vehicleRepository.existsByVin("UNIQUEVIN123")).isTrue()
    }

    @Test
    fun `existsByVin - returns false when VIN does not exist`() {
        assertThat(vehicleRepository.existsByVin("NONEXISTENTVIN")).isFalse()
    }


    @Test
    fun `findByVin - returns vehicle when VIN exists`() {
        saveVehicle(userA, "VIN-LOOKUP-001")

        val result = vehicleRepository.findByVin("VIN-LOOKUP-001")

        assertThat(result).isNotNull
        assertThat(result!!.vin).isEqualTo("VIN-LOOKUP-001")
    }

    @Test
    fun `findByVin - returns null when VIN does not exist`() {
        assertThat(vehicleRepository.findByVin("MISSING-VIN")).isNull()
    }


    @Test
    fun `save - persists vehicle and assigns an id`() {
        val vehicle = saveVehicle(userA, "VIN-SAVE-001")

        assertThat(vehicle.id).isGreaterThan(0L)
    }
}
