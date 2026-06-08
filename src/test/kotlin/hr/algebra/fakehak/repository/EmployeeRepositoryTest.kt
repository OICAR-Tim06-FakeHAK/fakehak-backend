package hr.algebra.fakehak.repository

import hr.algebra.fakehak.enum.EmployeeRole
import hr.algebra.fakehak.model.Employee
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest

@DataJpaTest
class EmployeeRepositoryTest {

    @Autowired private lateinit var employeeRepository: EmployeeRepository

    private fun saveEmployee(
        username: String = "dispatcher1",
        role: EmployeeRole = EmployeeRole.DISPATCHER,
        active: Boolean = true
    ): Employee = employeeRepository.save(
        Employee(
            username = username, password = "hashed",
            firstName = "Ana", lastName = "Kovač",
            role = role, active = active
        )
    )


    @Test
    fun `findByUsername - returns employee when username exists`() {
        saveEmployee(username = "dispatcher1")

        val result = employeeRepository.findByUsername("dispatcher1")

        assertThat(result).isNotNull
        assertThat(result!!.username).isEqualTo("dispatcher1")
    }

    @Test
    fun `findByUsername - returns null when username does not exist`() {
        assertThat(employeeRepository.findByUsername("nobody")).isNull()
    }

    @Test
    fun `findByUsername - is case-sensitive (different case returns null)`() {
        saveEmployee(username = "Dispatcher1")

        assertThat(employeeRepository.findByUsername("Dispatcher1")).isNotNull
        assertThat(employeeRepository.findByUsername("dispatcher1")).isNull()
    }


    @Test
    fun `existsByUsername - returns true when username exists`() {
        saveEmployee(username = "admin1")

        assertThat(employeeRepository.existsByUsername("admin1")).isTrue()
    }

    @Test
    fun `existsByUsername - returns false when username does not exist`() {
        assertThat(employeeRepository.existsByUsername("nonexistent")).isFalse()
    }


    @Test
    fun `save - persists employee and assigns an id`() {
        val employee = saveEmployee()

        assertThat(employee.id).isGreaterThan(0L)
    }

    @Test
    fun `findAll - returns all saved employees`() {
        saveEmployee("dispatcher1")
        saveEmployee("admin1", EmployeeRole.ADMIN)

        assertThat(employeeRepository.findAll()).hasSize(2)
    }

    @Test
    fun `findByUsername - returns employee with correct role`() {
        saveEmployee(username = "admin1", role = EmployeeRole.ADMIN)

        val result = employeeRepository.findByUsername("admin1")

        assertThat(result!!.role).isEqualTo(EmployeeRole.ADMIN)
    }

    @Test
    fun `findByUsername - returns inactive employee`() {
        saveEmployee(username = "inactive1", active = false)

        val result = employeeRepository.findByUsername("inactive1")

        assertThat(result).isNotNull
        assertThat(result!!.active).isFalse()
    }
}
