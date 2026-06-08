package hr.algebra.fakehak.security

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.core.userdetails.User

class JwtServiceTest {

    private lateinit var jwtService: JwtService

    private val secret = "test-secret-key-that-is-long-enough-for-hs256-algorithm-12345"
    private val expirationMs = 3_600_000L // 1 hour

    @BeforeEach
    fun setUp() {
        jwtService = JwtService(secret = secret, expirationMs = expirationMs)
    }


    @Test
    fun `generateToken - extracted username matches the one used to generate the token`() {
        val token = jwtService.generateToken("ivan@example.com", "USER")

        assertThat(jwtService.extractUsername(token)).isEqualTo("ivan@example.com")
    }

    @Test
    fun `generateToken - extracted role matches the one used to generate the token`() {
        val token = jwtService.generateToken("dispatcher1", "ADMIN")

        assertThat(jwtService.extractRole(token)).isEqualTo("ADMIN")
    }

    @Test
    fun `generateToken - different usernames produce different tokens`() {
        val token1 = jwtService.generateToken("userA", "USER")
        val token2 = jwtService.generateToken("userB", "USER")

        assertThat(token1).isNotEqualTo(token2)
    }


    @Test
    fun `isTokenValid - returns true for a valid token with matching username`() {
        val token = jwtService.generateToken("ivan@example.com", "USER")
        val userDetails = buildUserDetails("ivan@example.com", "ROLE_USER")

        assertThat(jwtService.isTokenValid(token, userDetails)).isTrue()
    }

    @Test
    fun `isTokenValid - returns false when username in token does not match UserDetails`() {
        val token = jwtService.generateToken("ivan@example.com", "USER")
        val userDetails = buildUserDetails("other@example.com", "ROLE_USER")

        assertThat(jwtService.isTokenValid(token, userDetails)).isFalse()
    }


    @Test
    fun `isTokenValid - throws when token is already expired`() {
        val expiredJwtService = JwtService(secret = secret, expirationMs = -60_000L)
        val token = expiredJwtService.generateToken("ivan@example.com", "USER")

        // JJWT throws ExpiredJwtException at parse time, not returning false
        assertThrows<Exception> {
            expiredJwtService.extractUsername(token)
        }
    }


    @Test
    fun `extractUsername - throws exception for a tampered token`() {
        val token = jwtService.generateToken("ivan@example.com", "USER")
        val tampered = token.dropLast(10) + "TAMPERED!!"

        assertThrows<Exception> {
            jwtService.extractUsername(tampered)
        }
    }

    @Test
    fun `extractUsername - throws exception for an empty string`() {
        assertThrows<Exception> {
            jwtService.extractUsername("")
        }
    }


    @Test
    fun `JwtService - throws IllegalArgumentException when secret is shorter than 32 bytes`() {
        val shortSecretService = JwtService(secret = "tooshort", expirationMs = expirationMs)

        assertThrows<IllegalArgumentException> {
            shortSecretService.generateToken("user", "ROLE")
        }
    }


    private fun buildUserDetails(username: String, role: String) =
        User.builder()
            .username(username)
            .password("irrelevant")
            .authorities(SimpleGrantedAuthority(role))
            .build()
}
