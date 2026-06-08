package hr.algebra.fakehak.repository

import hr.algebra.fakehak.enum.EmployeeRole
import hr.algebra.fakehak.model.Case
import hr.algebra.fakehak.model.Employee
import hr.algebra.fakehak.model.Note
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
class NoteRepositoryTest {

    @Autowired private lateinit var noteRepository: NoteRepository
    @Autowired private lateinit var em: TestEntityManager

    private lateinit var towCase: Case
    private lateinit var otherCase: Case
    private lateinit var employee: Employee

    @BeforeEach
    fun setUp() {
        val user = em.persist(
            User(firstName = "Ivan", lastName = "H", phoneNumber = "091", email = "a@test.com", password = "h")
        )
        val vehicle = em.persist(
            Vehicle(brand = "Toyota", model = "Corolla", vin = "VIN-A", registrationPlate = "ZG-A",
                firstRegistrationDate = LocalDate.of(2020, 1, 1), user = user)
        )
        employee = em.persist(
            Employee(username = "disp1", password = "h", firstName = "Ana", lastName = "K",
                role = EmployeeRole.DISPATCHER)
        )
        towCase = em.persist(
            Case(user = user, vehicle = vehicle, latitude = 45.8, longitude = 15.9)
        )
        otherCase = em.persist(
            Case(user = user, vehicle = vehicle, latitude = 46.0, longitude = 16.0)
        )
        em.flush()
    }

    private fun saveNote(content: String, case: Case = towCase): Note =
        noteRepository.save(Note(content = content, towCase = case, employee = employee))


    @Test
    fun `findAllByTowCaseIdOrderByCreatedAtAsc - returns notes for the given case`() {
        saveNote("First note")
        saveNote("Second note")
        saveNote("Note on other case", otherCase)

        val result = noteRepository.findAllByTowCaseIdOrderByCreatedAtAsc(towCase.id)

        assertThat(result).hasSize(2)
        assertThat(result.map { it.content }).containsExactlyInAnyOrder("First note", "Second note")
    }

    @Test
    fun `findAllByTowCaseIdOrderByCreatedAtAsc - returns empty list when case has no notes`() {
        assertThat(noteRepository.findAllByTowCaseIdOrderByCreatedAtAsc(towCase.id)).isEmpty()
    }

    @Test
    fun `findAllByTowCaseIdOrderByCreatedAtAsc - does not return notes from other cases`() {
        saveNote("Only for other case", otherCase)

        val result = noteRepository.findAllByTowCaseIdOrderByCreatedAtAsc(towCase.id)

        assertThat(result).isEmpty()
    }

    @Test
    fun `findAllByTowCaseIdOrderByCreatedAtAsc - returns all three notes for the case`() {
        saveNote("Alpha")
        saveNote("Beta")
        saveNote("Gamma")
        em.flush()
        em.clear()

        val result = noteRepository.findAllByTowCaseIdOrderByCreatedAtAsc(towCase.id)

        assertThat(result).hasSize(3)
        assertThat(result.map { it.content }).containsExactlyInAnyOrder("Alpha", "Beta", "Gamma")
    }


    @Test
    fun `save - persists note with correct case and employee references`() {
        val note = saveNote("Test content")

        assertThat(note.id).isGreaterThan(0L)
        assertThat(note.content).isEqualTo("Test content")
        assertThat(note.towCase.id).isEqualTo(towCase.id)
        assertThat(note.employee.id).isEqualTo(employee.id)
    }
}
