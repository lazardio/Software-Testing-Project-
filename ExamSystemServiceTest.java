package exam;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.NoSuchElementException;

import static org.junit.jupiter.api.Assertions.*;

class ExamSystemServiceTest {

    private ExamSystemService service;
    private int instructorId;

    @BeforeEach
    void setUp() {
        service = new ExamSystemService();
        ExamSystemService.User instructor = service.login("instructor@uni.edu", "Instructor@123");
        instructorId = instructor.id();
    }

    @Test
    @DisplayName("R01-R02: Student registration and login validation")
    void testRegistrationAndLogin() {
        ExamSystemService.User student = service.registerStudent("Joud", "joud@uni.edu", "Pass@123");
        assertEquals("STUDENT", student.role());
        assertTrue(student.active());

        ExamSystemService.User loggedIn = service.login("JOUD@UNI.EDU", "Pass@123");
        assertEquals(student.id(), loggedIn.id());

        assertThrows(IllegalStateException.class, () ->
                service.registerStudent("Joud2", "joud@uni.edu", "Pass@123"));
        assertThrows(IllegalArgumentException.class, () ->
                service.registerStudent("A", "bad@uni.edu", "Pass@123"));
        assertThrows(SecurityException.class, () ->
                service.login("joud@uni.edu", "WrongPass"));
    }

    @Test
    @DisplayName("R03-R05: Question CRUD, ownership, and active-exam lock")
    void testQuestionCrudAndLock() {
        ExamSystemService.Question q = service.addQuestion(
                instructorId, "2 + 2?", List.of("3", "4", "5"), 1, 5);
        assertEquals(5, q.marks());

        ExamSystemService.Question edited = service.editQuestion(
                instructorId, q.id(), "2 + 2 = ?", List.of("3", "4", "5"), 1, 10);
        assertEquals(10, edited.marks());

        assertThrows(SecurityException.class, () ->
                service.editQuestion(999, q.id(), "X", List.of("A", "B"), 0, 5));

        assertTrue(service.deleteQuestion(instructorId, q.id()));
        assertThrows(NoSuchElementException.class, () ->
                service.deleteQuestion(instructorId, q.id()));
    }

    @Test
    @DisplayName("R06-R08: Duration (10-120), question count (1-50), and exam creation")
    void testExamCreationAndBoundaries() {
        assertEquals(10, service.validateDuration(10));
        assertEquals(120, service.validateDuration(120));
        assertThrows(IllegalArgumentException.class, () -> service.validateDuration(9));
        assertThrows(IllegalArgumentException.class, () -> service.validateDuration(121));

        ExamSystemService.Question q1 = service.addQuestion(instructorId, "Q1", List.of("T", "F"), 0, 10);
        assertEquals(1, service.validateQuestionCount(1, 1));
        assertThrows(IllegalArgumentException.class, () -> service.validateQuestionCount(0, 1));
        assertThrows(IllegalArgumentException.class, () -> service.validateQuestionCount(2, 1));

        long now = 1_700_000_000L;
        ExamSystemService.Exam exam = service.createExam(
                instructorId, "Midterm Exam", 60, now - 100, now + 3600, List.of(q1.id()));
        assertEquals("PUBLISHED", exam.status());

        assertThrows(IllegalStateException.class, () -> service.deleteQuestion(instructorId, q1.id()));
    }

    @Test
    @DisplayName("R09-R15: Availability, single attempt, navigation, submit, and auto-submit")
    void testExamFlowAndAutoSubmit() {
        long now = 1_700_000_000L;
        ExamSystemService.Question q1 = service.addQuestion(instructorId, "Q1", List.of("A", "B"), 0, 10);
        ExamSystemService.Question q2 = service.addQuestion(instructorId, "Q2", List.of("A", "B"), 1, 10);
        ExamSystemService.Exam exam = service.createExam(
                instructorId, "Quiz 1", 15, now - 60, now + 7200, List.of(q1.id(), q2.id()));

        assertEquals(1, service.getAvailableExams(now).size());
        assertEquals(0, service.getAvailableExams(now + 10_000).size());

        ExamSystemService.User student = service.registerStudent("Ali", "ali@uni.edu", "Pass@123");
        ExamSystemService.Attempt attempt = service.startExam(student.id(), exam.id(), now);
        assertEquals("ACTIVE", attempt.status());

        assertThrows(IllegalStateException.class, () -> service.startExam(student.id(), exam.id(), now + 10));

        assertEquals(2, service.navigate(1, 2, "NEXT"));
        assertEquals(1, service.navigate(2, 2, "PREV"));
        assertEquals(2, service.navigate(2, 2, "NEXT"));

        service.saveAnswer(student.id(), attempt.id(), q1.id(), 0);
        service.saveAnswer(student.id(), attempt.id(), q2.id(), 0);

        ExamSystemService.Attempt autoSubmitted = service.checkAndAutoSubmit(student.id(), attempt.id(), now + 15 * 60L);
        assertEquals("SUBMITTED", autoSubmitted.status());
        assertEquals(50.0, autoSubmitted.percentage());
        assertEquals("Good", autoSubmitted.classification());
    }

    @Test
    @DisplayName("R16-R20: Percentage, grade classification, result, history, and statistics")
    void testGradingHistoryAndStatistics() {
        assertEquals(0.0, service.calculatePercentage(0, 20));
        assertEquals(50.0, service.calculatePercentage(10, 20));
        assertEquals(100.0, service.calculatePercentage(20, 20));
        assertThrows(IllegalArgumentException.class, () -> service.calculatePercentage(25, 20));

        assertEquals("Fail", service.classifyGrade(49.9));
        assertEquals("Good", service.classifyGrade(50.0));
        assertEquals("Good", service.classifyGrade(79.9));
        assertEquals("Excellent", service.classifyGrade(80.0));
        assertThrows(IllegalArgumentException.class, () -> service.classifyGrade(-1));
        assertThrows(IllegalArgumentException.class, () -> service.classifyGrade(101));

        long now = 1_700_000_000L;
        ExamSystemService.Question q1 = service.addQuestion(instructorId, "Q1", List.of("A", "B"), 1, 10);
        ExamSystemService.Exam exam = service.createExam(
                instructorId, "Final", 30, now - 10, now + 3600, List.of(q1.id()));
        ExamSystemService.User student = service.registerStudent("Sami", "sami@uni.edu", "Pass@123");
        ExamSystemService.Attempt attempt = service.startExam(student.id(), exam.id(), now);
        service.saveAnswer(student.id(), attempt.id(), q1.id(), 1);
        service.submitExam(student.id(), attempt.id(), now + 120);

        assertEquals("SUBMITTED", service.viewResult(student.id(), attempt.id()).status());
        assertEquals(1, service.viewHistory(student.id()).size());
        assertEquals("Count: 1, Average: 100.00", service.getExamStatistics(instructorId, exam.id()));
    }
}