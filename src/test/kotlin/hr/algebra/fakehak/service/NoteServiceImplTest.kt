package hr.algebra.fakehak.service

import hr.algebra.fakehak.dto.note.NoteCreateRequestDto
import hr.algebra.fakehak.enum.EmployeeRole
import hr.algebra.fakehak.exception.ResourceNotFoundException
import hr.algebra.fakehak.model.Case
import hr.algebra.fakehak.model.Employee
import hr.algebra.fakehak.model.Note
import hr.algebra.fakehak.model.User
import hr.algebra.fakehak.model.Vehicle
import hr.algebra.fakehak.repository.CaseRepository
import hr.algebra.fakehak.repository.EmployeeRepository
import hr.algebra.fakehak.repository.NoteRepository
import hr.algebra.fakehak.service.impl.NoteServiceImpl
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
class NoteServiceImplTest {

    @Mock private lateinit var noteRepository: NoteRepository
    @Mock private lateinit var caseRepository: CaseRepository
    @Mock private lateinit var employeeRepository: EmployeeRepository
    @InjectMocks private lateinit var noteService: NoteServiceImpl

    private fun makeUser() = User(
        firstName = "Ivan", lastName = "Horvat",
        phoneNumber = "091111", email = "ivan@test.com", password = "hashed"
    )

    private fun makeEmployee() = Employee(
        username = "dispatcher1", password = "hashed",
        firstName = "Ana", lastName = "Kovač", role = EmployeeRole.DISPATCHER
    )

    private fun makeVehicle(user: User) = Vehicle(
        brand = "Toyota", model = "Corolla",
        vin = "VIN123", registrationPlate = "ZG-001-AA",
        firstRegistrationDate = LocalDate.of(2020, 1, 1), user = user
    )

    private fun makeCase(user: User): Case {
        val vehicle = makeVehicle(user)
        return Case(user = user, vehicle = vehicle, latitude = 45.8, longitude = 15.9)
    }


    @Test
    fun `addNote - success when case and employee exist`() {
        val user = makeUser()
        val towCase = makeCase(user)
        val employee = makeEmployee()
        val request = NoteCreateRequestDto(content = "Vehicle secured", employeeId = 1L)

        whenever(caseRepository.findById(1L)).thenReturn(Optional.of(towCase))
        whenever(employeeRepository.findById(1L)).thenReturn(Optional.of(employee))
        whenever(noteRepository.save(any())).thenAnswer { it.arguments[0] as Note }

        val result = noteService.addNote(caseId = 1L, request = request)

        assertThat(result.content).isEqualTo("Vehicle secured")
        assertThat(result.employeeName).isEqualTo("Ana Kovač")
        verify(noteRepository).save(any())
    }

    @Test
    fun `addNote - throws ResourceNotFoundException when case does not exist`() {
        whenever(caseRepository.findById(99L)).thenReturn(Optional.empty())

        assertThrows<ResourceNotFoundException> {
            noteService.addNote(caseId = 99L, request = NoteCreateRequestDto("content", 1L))
        }
    }

    @Test
    fun `addNote - throws ResourceNotFoundException when employee does not exist`() {
        val user = makeUser()
        val towCase = makeCase(user)

        whenever(caseRepository.findById(1L)).thenReturn(Optional.of(towCase))
        whenever(employeeRepository.findById(99L)).thenReturn(Optional.empty())

        assertThrows<ResourceNotFoundException> {
            noteService.addNote(caseId = 1L, request = NoteCreateRequestDto("content", 99L))
        }
    }

    @Test
    fun `addNote - note is associated with the correct case and employee`() {
        val user = makeUser()
        val towCase = makeCase(user)
        val employee = makeEmployee()
        val request = NoteCreateRequestDto(content = "Tow truck dispatched", employeeId = 1L)

        whenever(caseRepository.findById(1L)).thenReturn(Optional.of(towCase))
        whenever(employeeRepository.findById(1L)).thenReturn(Optional.of(employee))
        whenever(noteRepository.save(any<Note>())).thenAnswer { invocation ->
            val note = invocation.arguments[0] as Note
            assertThat(note.towCase).isEqualTo(towCase)
            assertThat(note.employee).isEqualTo(employee)
            note
        }

        noteService.addNote(caseId = 1L, request = request)
    }

    @Test
    fun `getNotesByCase - returns notes ordered by creation time`() {
        val user = makeUser()
        val towCase = makeCase(user)
        val employee = makeEmployee()
        val notes = listOf(
            Note(content = "First note", towCase = towCase, employee = employee),
            Note(content = "Second note", towCase = towCase, employee = employee),
            Note(content = "Third note", towCase = towCase, employee = employee)
        )

        whenever(noteRepository.findAllByTowCaseIdOrderByCreatedAtAsc(1L)).thenReturn(notes)

        val result = noteService.getNotesByCase(caseId = 1L)

        assertThat(result).hasSize(3)
        assertThat(result.map { it.content }).containsExactly("First note", "Second note", "Third note")
    }

    @Test
    fun `getNotesByCase - returns empty list when no notes exist for case`() {
        whenever(noteRepository.findAllByTowCaseIdOrderByCreatedAtAsc(1L)).thenReturn(emptyList())

        assertThat(noteService.getNotesByCase(caseId = 1L)).isEmpty()
    }
}
