package hr.algebra.fakehak.service

import hr.algebra.fakehak.dto.user.UserRegistrationRequestDto
import hr.algebra.fakehak.dto.user.UserUpdateRequestDto
import hr.algebra.fakehak.exception.DuplicateResourceException
import hr.algebra.fakehak.exception.ResourceNotFoundException
import hr.algebra.fakehak.model.User
import hr.algebra.fakehak.repository.UserRepository
import hr.algebra.fakehak.service.impl.UserServiceImpl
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
import org.springframework.security.crypto.password.PasswordEncoder
import java.util.Optional

@ExtendWith(MockitoExtension::class)
class UserServiceImplTest {

    @Mock private lateinit var userRepository: UserRepository
    @Mock private lateinit var passwordEncoder: PasswordEncoder
    @InjectMocks private lateinit var userService: UserServiceImpl


    private fun makeUser(
        email: String = "john@example.com",
        phone: String = "0911234567"
    ) = User(
        firstName = "John",
        lastName = "Doe",
        phoneNumber = phone,
        email = email,
        password = "hashed"
    )

    private fun registrationRequest(
        email: String = "john@example.com",
        phone: String = "0911234567"
    ) = UserRegistrationRequestDto(
        firstName = "John",
        lastName = "Doe",
        phoneNumber = phone,
        email = email,
        password = "secret123"
    )


    @Test
    fun `register - success when email and phone are unique`() {
        val request = registrationRequest()
        val user = makeUser()

        whenever(userRepository.existsByEmail(request.email)).thenReturn(false)
        whenever(userRepository.existsByPhoneNumber(request.phoneNumber)).thenReturn(false)
        whenever(passwordEncoder.encode(request.password)).thenReturn("hashed")
        whenever(userRepository.save(any())).thenReturn(user)

        val result = userService.register(request)

        assertThat(result.email).isEqualTo(request.email)
        assertThat(result.firstName).isEqualTo(request.firstName)
        verify(userRepository).save(any())
    }

    @Test
    fun `register - throws DuplicateResourceException when email already exists`() {
        whenever(userRepository.existsByEmail(any())).thenReturn(true)

        assertThrows<DuplicateResourceException> {
            userService.register(registrationRequest())
        }

        verify(userRepository, never()).save(any())
    }

    @Test
    fun `register - throws DuplicateResourceException when phone already exists`() {
        whenever(userRepository.existsByEmail(any())).thenReturn(false)
        whenever(userRepository.existsByPhoneNumber(any())).thenReturn(true)

        assertThrows<DuplicateResourceException> {
            userService.register(registrationRequest())
        }

        verify(userRepository, never()).save(any())
    }

    @Test
    fun `register - password is encoded before saving`() {
        val request = registrationRequest()

        whenever(userRepository.existsByEmail(any())).thenReturn(false)
        whenever(userRepository.existsByPhoneNumber(any())).thenReturn(false)
        whenever(passwordEncoder.encode(request.password)).thenReturn("bcrypt-hashed")
        whenever(userRepository.save(any<User>())).thenAnswer { invocation ->
            invocation.arguments[0] as User
        }

        userService.register(request)

        verify(passwordEncoder).encode(request.password)
    }


    @Test
    fun `getById - returns user DTO when found`() {
        val user = makeUser()
        whenever(userRepository.findById(1L)).thenReturn(Optional.of(user))

        val result = userService.getById(1L)

        assertThat(result.email).isEqualTo(user.email)
        assertThat(result.firstName).isEqualTo(user.firstName)
    }

    @Test
    fun `getById - throws ResourceNotFoundException when user does not exist`() {
        whenever(userRepository.findById(99L)).thenReturn(Optional.empty())

        assertThrows<ResourceNotFoundException> {
            userService.getById(99L)
        }
    }


    @Test
    fun `getByUsername - returns user DTO when found by email`() {
        val user = makeUser()
        whenever(userRepository.findByEmail(user.email)).thenReturn(Optional.of(user))

        val result = userService.getByUsername(user.email)

        assertThat(result.email).isEqualTo(user.email)
    }

    @Test
    fun `getByUsername - throws ResourceNotFoundException when email not found`() {
        whenever(userRepository.findByEmail(any())).thenReturn(Optional.empty())

        assertThrows<ResourceNotFoundException> {
            userService.getByUsername("nobody@example.com")
        }
    }


    @Test
    fun `getAll - returns all users mapped to DTOs`() {
        val users = listOf(makeUser("a@test.com", "091"), makeUser("b@test.com", "092"))
        whenever(userRepository.findAll()).thenReturn(users)

        val result = userService.getAll()

        assertThat(result).hasSize(2)
        assertThat(result.map { it.email }).containsExactly("a@test.com", "b@test.com")
    }

    @Test
    fun `getAll - returns empty list when no users exist`() {
        whenever(userRepository.findAll()).thenReturn(emptyList())

        assertThat(userService.getAll()).isEmpty()
    }


    @Test
    fun `update - updates first and last name`() {
        val user = makeUser()
        val request = UserUpdateRequestDto(firstName = "Jane", lastName = "Smith")

        whenever(userRepository.findById(1L)).thenReturn(Optional.of(user))
        whenever(userRepository.save(any())).thenAnswer { it.arguments[0] as User }

        val result = userService.update(1L, request)

        assertThat(result.firstName).isEqualTo("Jane")
        assertThat(result.lastName).isEqualTo("Smith")
    }

    @Test
    fun `update - throws DuplicateResourceException when new email already taken by another user`() {
        val user = makeUser(email = "old@test.com")
        val request = UserUpdateRequestDto(email = "taken@test.com")

        whenever(userRepository.findById(1L)).thenReturn(Optional.of(user))
        whenever(userRepository.existsByEmail("taken@test.com")).thenReturn(true)

        assertThrows<DuplicateResourceException> {
            userService.update(1L, request)
        }
    }

    @Test
    fun `update - throws DuplicateResourceException when new phone already taken by another user`() {
        val user = makeUser(phone = "091111")
        val request = UserUpdateRequestDto(phoneNumber = "092222")

        whenever(userRepository.findById(1L)).thenReturn(Optional.of(user))
        whenever(userRepository.existsByPhoneNumber("092222")).thenReturn(true)

        assertThrows<DuplicateResourceException> {
            userService.update(1L, request)
        }
    }

    @Test
    fun `update - does not check duplicate when email is unchanged`() {
        val user = makeUser(email = "same@test.com")
        val request = UserUpdateRequestDto(email = "same@test.com")

        whenever(userRepository.findById(1L)).thenReturn(Optional.of(user))
        whenever(userRepository.save(any())).thenAnswer { it.arguments[0] as User }

        userService.update(1L, request)

        verify(userRepository, never()).existsByEmail(any())
    }

    @Test
    fun `update - throws ResourceNotFoundException when user does not exist`() {
        whenever(userRepository.findById(99L)).thenReturn(Optional.empty())

        assertThrows<ResourceNotFoundException> {
            userService.update(99L, UserUpdateRequestDto())
        }
    }

    @Test
    fun `delete - removes user when found`() {
        val user = makeUser()
        whenever(userRepository.findById(1L)).thenReturn(Optional.of(user))

        userService.delete(1L)

        verify(userRepository).delete(user)
    }

    @Test
    fun `delete - throws ResourceNotFoundException when user does not exist`() {
        whenever(userRepository.findById(99L)).thenReturn(Optional.empty())

        assertThrows<ResourceNotFoundException> {
            userService.delete(99L)
        }

        verify(userRepository, never()).delete(any())
    }
}
