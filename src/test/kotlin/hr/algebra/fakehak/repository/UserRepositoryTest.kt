package hr.algebra.fakehak.repository

import hr.algebra.fakehak.model.User
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest

@DataJpaTest
class UserRepositoryTest {

    @Autowired private lateinit var userRepository: UserRepository

    private fun saveUser(
        email: String = "ivan@test.com",
        phone: String = "0911234567"
    ): User = userRepository.save(
        User(
            firstName = "Ivan", lastName = "Horvat",
            phoneNumber = phone, email = email, password = "hashed"
        )
    )


    @Test
    fun `findByEmail - returns user when email exists`() {
        saveUser(email = "ivan@test.com")

        val result = userRepository.findByEmail("ivan@test.com")

        assertThat(result).isPresent
        assertThat(result.get().email).isEqualTo("ivan@test.com")
    }

    @Test
    fun `findByEmail - returns empty Optional when email does not exist`() {
        val result = userRepository.findByEmail("nobody@test.com")

        assertThat(result).isEmpty
    }


    @Test
    fun `existsByEmail - returns true when email exists`() {
        saveUser(email = "existing@test.com")

        assertThat(userRepository.existsByEmail("existing@test.com")).isTrue()
    }

    @Test
    fun `existsByEmail - returns false when email does not exist`() {
        assertThat(userRepository.existsByEmail("missing@test.com")).isFalse()
    }


    @Test
    fun `existsByPhoneNumber - returns true when phone exists`() {
        saveUser(phone = "0911234567")

        assertThat(userRepository.existsByPhoneNumber("0911234567")).isTrue()
    }

    @Test
    fun `existsByPhoneNumber - returns false when phone does not exist`() {
        assertThat(userRepository.existsByPhoneNumber("0999999999")).isFalse()
    }


    @Test
    fun `findByPhoneNumber - returns user when phone exists`() {
        saveUser(phone = "0911112233")

        val result = userRepository.findByPhoneNumber("0911112233")

        assertThat(result).isNotNull
        assertThat(result!!.phoneNumber).isEqualTo("0911112233")
    }

    @Test
    fun `findByPhoneNumber - returns null when phone does not exist`() {
        assertThat(userRepository.findByPhoneNumber("0000000000")).isNull()
    }

    @Test
    fun `save - persists user and assigns an id`() {
        val user = saveUser()

        assertThat(user.id).isGreaterThan(0L)
        assertThat(userRepository.findAll()).hasSize(1)
    }
}
