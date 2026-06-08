package hr.algebra.fakehak.service

import hr.algebra.fakehak.dto.login.LoginRequestDto
import hr.algebra.fakehak.enum.EmployeeRole
import hr.algebra.fakehak.exception.InvalidOperationException
import hr.algebra.fakehak.model.Employee
import hr.algebra.fakehak.model.User
import hr.algebra.fakehak.repository.EmployeeRepository
import hr.algebra.fakehak.repository.UserRepository
import hr.algebra.fakehak.security.JwtService
import hr.algebra.fakehak.service.impl.AuthServiceImpl
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.InjectMocks
import org.mockito.Mock
import org.mockito.junit.jupiter.MockitoExtension
import org.mockito.kotlin.any
import org.mockito.kotlin.whenever
import org.springframework.security.crypto.password.PasswordEncoder
import java.util.Optional

@ExtendWith(MockitoExtension::class)
class AuthServiceImplTest {

    @Mock private lateinit var employeeRepository: EmployeeRepository
    @Mock private lateinit var userRepository: UserRepository
    @Mock private lateinit var passwordEncoder: PasswordEncoder
    @Mock private lateinit var jwtService: JwtService
    @InjectMocks private lateinit var authService: AuthServiceImpl


    private fun makeEmployee(
        username: String = "dispatcher1",
        active: Boolean = true,
        role: EmployeeRole = EmployeeRole.DISPATCHER
    ) = Employee(
        username = username, password = "hashed",
        firstName = "Ana", lastName = "Kovač", role = role, active = active
    )

    private fun makeUser(email: String = "user@example.com") = User(
        firstName = "Ivan", lastName = "Horvat",
        phoneNumber = "091111", email = email, password = "hashed"
    )


    @Test
    fun `login - employee login succeeds with correct credentials`() {
        val employee = makeEmployee(role = EmployeeRole.ADMIN)
        val request = LoginRequestDto(identifier = "dispatcher1", password = "secret")

        whenever(employeeRepository.findByUsername("dispatcher1")).thenReturn(employee)
        whenever(passwordEncoder.matches("secret", "hashed")).thenReturn(true)
        whenever(jwtService.generateToken(employee.username, employee.role.name)).thenReturn("jwt-token")

        val result = authService.login(request)

        assertThat(result.token).isEqualTo("jwt-token")
        assertThat(result.role).isEqualTo("ADMIN")
    }

    @Test
    fun `login - employee login fails when account is deactivated`() {
        val employee = makeEmployee(active = false)
        val request = LoginRequestDto(identifier = "dispatcher1", password = "secret")

        whenever(employeeRepository.findByUsername("dispatcher1")).thenReturn(employee)

        assertThrows<InvalidOperationException> { authService.login(request) }
    }

    @Test
    fun `login - employee login fails when password is wrong`() {
        val employee = makeEmployee()
        val request = LoginRequestDto(identifier = "dispatcher1", password = "wrong")

        whenever(employeeRepository.findByUsername("dispatcher1")).thenReturn(employee)
        whenever(passwordEncoder.matches("wrong", "hashed")).thenReturn(false)

        assertThrows<InvalidOperationException> { authService.login(request) }
    }


    @Test
    fun `login - user login succeeds with correct credentials`() {
        val user = makeUser()
        val request = LoginRequestDto(identifier = "user@example.com", password = "secret")

        whenever(employeeRepository.findByUsername("user@example.com")).thenReturn(null)
        whenever(userRepository.findByEmail("user@example.com")).thenReturn(Optional.of(user))
        whenever(passwordEncoder.matches("secret", "hashed")).thenReturn(true)
        whenever(jwtService.generateToken(user.email, "USER")).thenReturn("user-jwt-token")

        val result = authService.login(request)

        assertThat(result.token).isEqualTo("user-jwt-token")
        assertThat(result.role).isEqualTo("USER")
    }

    @Test
    fun `login - user login fails when password is wrong`() {
        val user = makeUser()
        val request = LoginRequestDto(identifier = "user@example.com", password = "bad-pass")

        whenever(employeeRepository.findByUsername("user@example.com")).thenReturn(null)
        whenever(userRepository.findByEmail("user@example.com")).thenReturn(Optional.of(user))
        whenever(passwordEncoder.matches("bad-pass", "hashed")).thenReturn(false)

        assertThrows<InvalidOperationException> { authService.login(request) }
    }


    @Test
    fun `login - throws InvalidOperationException when identifier matches no account`() {
        val request = LoginRequestDto(identifier = "nobody", password = "pass")

        whenever(employeeRepository.findByUsername("nobody")).thenReturn(null)
        whenever(userRepository.findByEmail("nobody")).thenReturn(Optional.empty())

        assertThrows<InvalidOperationException> { authService.login(request) }
    }


    @Test
    fun `login - employee match is tried before user lookup`() {
        val employee = makeEmployee()
        val request = LoginRequestDto(identifier = "dispatcher1", password = "secret")

        whenever(employeeRepository.findByUsername("dispatcher1")).thenReturn(employee)
        whenever(passwordEncoder.matches("secret", "hashed")).thenReturn(true)
        whenever(jwtService.generateToken(any(), any())).thenReturn("token")

        authService.login(request)

        org.mockito.kotlin.verifyNoInteractions(userRepository)
    }
}
