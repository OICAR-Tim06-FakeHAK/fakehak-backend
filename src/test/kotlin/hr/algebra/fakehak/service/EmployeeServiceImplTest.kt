package hr.algebra.fakehak.service

import hr.algebra.fakehak.dto.employee.EmployeeCreateRequestDto
import hr.algebra.fakehak.dto.employee.EmployeeUpdateRequestDto
import hr.algebra.fakehak.enum.EmployeeRole
import hr.algebra.fakehak.exception.DuplicateResourceException
import hr.algebra.fakehak.exception.ResourceNotFoundException
import hr.algebra.fakehak.model.Employee
import hr.algebra.fakehak.repository.EmployeeRepository
import hr.algebra.fakehak.service.impl.EmployeeServiceImpl
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.InjectMocks
import org.mockito.Mock
import org.mockito.junit.jupiter.MockitoExtension
import org.mockito.kotlin.any
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import org.springframework.security.crypto.password.PasswordEncoder
import java.util.Optional

@ExtendWith(MockitoExtension::class)
class EmployeeServiceImplTest {

    @Mock private lateinit var employeeRepository: EmployeeRepository
    @Mock private lateinit var passwordEncoder: PasswordEncoder
    @InjectMocks private lateinit var employeeService: EmployeeServiceImpl


    private fun makeEmployee(
        username: String = "dispatcher1",
        role: EmployeeRole = EmployeeRole.DISPATCHER,
        active: Boolean = true
    ) = Employee(
        username = username, password = "hashed",
        firstName = "Ana", lastName = "Kovač",
        role = role, active = active
    )

    private fun createRequest(
        username: String = "dispatcher1",
        role: EmployeeRole = EmployeeRole.DISPATCHER
    ) = EmployeeCreateRequestDto(
        username = username, password = "secret123",
        firstName = "Ana", lastName = "Kovač", role = role
    )


    @Test
    fun `create - success when username is unique`() {
        val request = createRequest()

        whenever(employeeRepository.existsByUsername(request.username)).thenReturn(false)
        whenever(passwordEncoder.encode(request.password)).thenReturn("hashed")
        whenever(employeeRepository.save(any())).thenAnswer { it.arguments[0] as Employee }

        val result = employeeService.create(request)

        assertThat(result.username).isEqualTo(request.username)
        assertThat(result.role).isEqualTo(EmployeeRole.DISPATCHER)
        assertThat(result.active).isTrue()
        verify(employeeRepository).save(any())
    }

    @Test
    fun `create - throws DuplicateResourceException when username already taken`() {
        whenever(employeeRepository.existsByUsername(any())).thenReturn(true)

        assertThrows<DuplicateResourceException> {
            employeeService.create(createRequest())
        }

        verify(employeeRepository, never()).save(any())
    }

    @Test
    fun `create - password is encoded before saving`() {
        val request = createRequest()

        whenever(employeeRepository.existsByUsername(any())).thenReturn(false)
        whenever(passwordEncoder.encode("secret123")).thenReturn("bcrypt-hash")
        whenever(employeeRepository.save(any())).thenAnswer { it.arguments[0] as Employee }

        employeeService.create(request)

        verify(passwordEncoder).encode("secret123")
    }

    @Test
    fun `getById - returns employee DTO when found`() {
        val employee = makeEmployee()
        whenever(employeeRepository.findById(1L)).thenReturn(Optional.of(employee))

        val result = employeeService.getById(1L)

        assertThat(result.username).isEqualTo(employee.username)
        assertThat(result.role).isEqualTo(employee.role)
    }

    @Test
    fun `getById - throws ResourceNotFoundException when employee does not exist`() {
        whenever(employeeRepository.findById(99L)).thenReturn(Optional.empty())

        assertThrows<ResourceNotFoundException> {
            employeeService.getById(99L)
        }
    }


    @Test
    fun `getAll - returns all employees mapped to DTOs`() {
        val employees = listOf(
            makeEmployee("dispatcher1"),
            makeEmployee("admin1", EmployeeRole.ADMIN)
        )
        whenever(employeeRepository.findAll()).thenReturn(employees)

        val result = employeeService.getAll()

        assertThat(result).hasSize(2)
        assertThat(result.map { it.username }).containsExactly("dispatcher1", "admin1")
    }


    @Test
    fun `update - updates first name, last name, role, and active flag`() {
        val employee = makeEmployee(role = EmployeeRole.DISPATCHER, active = true)
        val request = EmployeeUpdateRequestDto(
            firstName = "Marko",
            lastName = "Marković",
            role = EmployeeRole.ADMIN,
            active = false
        )

        whenever(employeeRepository.findById(1L)).thenReturn(Optional.of(employee))
        whenever(employeeRepository.save(any())).thenAnswer { it.arguments[0] as Employee }

        val result = employeeService.update(1L, request)

        assertThat(result.firstName).isEqualTo("Marko")
        assertThat(result.lastName).isEqualTo("Marković")
        assertThat(result.role).isEqualTo(EmployeeRole.ADMIN)
        assertThat(result.active).isFalse()
    }

    @Test
    fun `update - applies only provided fields (partial update)`() {
        val employee = makeEmployee(role = EmployeeRole.DISPATCHER)
        val request = EmployeeUpdateRequestDto(firstName = "Novi")

        whenever(employeeRepository.findById(1L)).thenReturn(Optional.of(employee))
        whenever(employeeRepository.save(any())).thenAnswer { it.arguments[0] as Employee }

        val result = employeeService.update(1L, request)

        assertThat(result.firstName).isEqualTo("Novi")
        assertThat(result.role).isEqualTo(EmployeeRole.DISPATCHER)
    }

    @Test
    fun `update - throws ResourceNotFoundException when employee not found`() {
        whenever(employeeRepository.findById(99L)).thenReturn(Optional.empty())

        assertThrows<ResourceNotFoundException> {
            employeeService.update(99L, EmployeeUpdateRequestDto())
        }
    }


    @Test
    fun `delete - sets active to false instead of removing the record`() {
        val employee = makeEmployee(active = true)
        whenever(employeeRepository.findById(1L)).thenReturn(Optional.of(employee))

        val captor = argumentCaptor<Employee>()
        whenever(employeeRepository.save(captor.capture())).thenAnswer { it.arguments[0] as Employee }

        employeeService.delete(1L)

        verify(employeeRepository).save(any())
        assertThat(captor.firstValue.active).isFalse()
        verify(employeeRepository, never()).delete(any())
    }

    @Test
    fun `delete - throws ResourceNotFoundException when employee does not exist`() {
        whenever(employeeRepository.findById(99L)).thenReturn(Optional.empty())

        assertThrows<ResourceNotFoundException> {
            employeeService.delete(99L)
        }

        verify(employeeRepository, never()).save(any())
        verify(employeeRepository, never()).delete(any())
    }
}
