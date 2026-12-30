package exam;

import java.time.Instant;
import java.util.*;

public class ExamSystemService {

    public record User(int id, String name, String email, String password, String role, boolean active) {}
    public record Question(int id, int instructorId, String text, List<String> options, int correctIndex, int marks, boolean inActiveExam) {}
    public record Exam(int id, int instructorId, String title, int durationMinutes, long startSec, long endSec, String status, List<Integer> questionIds) {}
    public record Attempt(int id, int examId, int studentId, long startedSec, Long submittedSec, String status, Map<Integer, Integer> answers, Double percentage, String classification) {}

    private final Map<String, User> usersByEmail = new HashMap<>();
    private final Map<Integer, User> usersById = new HashMap<>();
    private final Map<Integer, Question> questions = new HashMap<>();
    private final Map<Integer, Exam> exams = new HashMap<>();
    private final Map<Integer, Attempt> attempts = new HashMap<>();

    private int nextUserId = 1;
    private int nextQuestionId = 1;
    private int nextExamId = 1;
    private int nextAttemptId = 1;

    public ExamSystemService() {
        User inst = new User(nextUserId++, "Dr. Sara", "instructor@uni.edu", "Instructor@123", "INSTRUCTOR", true);
        usersByEmail.put(inst.email(), inst);
        usersById.put(inst.id(), inst);
    }

    // R01: Student Registration
    public User registerStudent(String name, String email, String password) {
        if (name == null) throw new IllegalArgumentException("Invalid name");
        String trimmedName = name.trim();
        if (trimmedName.length() < 2 || trimmedName.length() > 50) {
            throw new IllegalArgumentException("Name must be 2-50 chars");
        }
        if (email == null || email.length() > 254 || !email.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            throw new IllegalArgumentException("Invalid email");
        }
        if (usersByEmail.containsKey(email.toLowerCase(Locale.ROOT))) {
            throw new IllegalStateException("Duplicate email");
        }
        if (password == null || password.length() < 8 || password.length() > 64) {
            throw new IllegalArgumentException("Password must be 8-64 chars");
        }
        User user = new User(nextUserId++, trimmedName, email.toLowerCase(Locale.ROOT), password, "STUDENT", true);
        usersByEmail.put(user.email(), user);
        usersById.put(user.id(), user);
        return user;
    }

    // R02: User Login
    public User login(String email, String password) {
        if (email == null || password == null) throw new IllegalArgumentException("Missing credentials");
        User user = usersByEmail.get(email.toLowerCase(Locale.ROOT));
        if (user == null || !user.active() || !user.password().equals(password)) {
            throw new SecurityException("Invalid credentials");
        }
        return user;
    }

    // R03: Add Question
    public Question addQuestion(int instructorId, String text, List<String> options, int correctIndex, int marks) {
        validateQuestionInput(text, options, correctIndex, marks);
        Question q = new Question(nextQuestionId++, instructorId, text.trim(), List.copyOf(options), correctIndex, marks, false);
        questions.put(q.id(), q);
        return q;
    }

    // R04: Edit Question
    public Question editQuestion(int instructorId, int questionId, String text, List<String> options, int correctIndex, int marks) {
        if (questionId <= 0) throw new IllegalArgumentException("Invalid question ID");
        Question existing = questions.get(questionId);
        if (existing == null) throw new NoSuchElementException("Question not found");
        if (existing.instructorId() != instructorId) throw new SecurityException("Access denied");
        validateQuestionInput(text, options, correctIndex, marks);
        Question updated = new Question(existing.id(), existing.instructorId(), text.trim(), List.copyOf(options), correctIndex, marks, existing.inActiveExam());
        questions.put(questionId, updated);
        return updated;
    }

    // R05: Delete Question
    public boolean deleteQuestion(int instructorId, int questionId) {
        if (questionId <= 0) throw new IllegalArgumentException("Invalid question ID");
        Question existing = questions.get(questionId);
        if (existing == null) throw new NoSuchElementException("Question not found");
        if (existing.instructorId() != instructorId) throw new SecurityException("Access denied");
        if (existing.inActiveExam()) throw new IllegalStateException("Question in active exam");
        questions.remove(questionId);
        return true;
    }

    private void validateQuestionInput(String text, List<String> options, int correctIndex, int marks) {
        if (text == null) throw new IllegalArgumentException("Invalid text");
        String trimmed = text.trim();
        if (trimmed.length() < 1 || trimmed.length() > 500) throw new IllegalArgumentException("Text length 1-500");
        if (options == null || options.size() < 2 || options.size() > 5) throw new IllegalArgumentException("Options 2-5");
        for (String opt : options) {
            if (opt == null || opt.isBlank()) throw new IllegalArgumentException("Blank option");
        }
        if (correctIndex < 0 || correctIndex >= options.size()) throw new IllegalArgumentException("Invalid correct option");
        if (marks <= 0) throw new IllegalArgumentException("Marks must be positive");
    }

    // R06, R07, R08: Create Exam
    public Exam createExam(int instructorId, String title, int durationMinutes, long startSec, long endSec, List<Integer> questionIds) {
        if (title == null) throw new IllegalArgumentException("Invalid title");
        String trimmed = title.trim();
        if (trimmed.length() < 3 || trimmed.length() > 100) throw new IllegalArgumentException("Title 3-100");
        validateDuration(durationMinutes);
        if (endSec <= startSec) throw new IllegalArgumentException("End must be after start");
        validateQuestionCount(questionIds == null ? 0 : questionIds.size(), questions.size());

        for (int qId : questionIds) {
            Question q = questions.get(qId);
            if (q == null) throw new NoSuchElementException("Question missing: " + qId);
            questions.put(qId, new Question(q.id(), q.instructorId(), q.text(), q.options(), q.correctIndex(), q.marks(), true));
        }

        Exam exam = new Exam(nextExamId++, instructorId, trimmed, durationMinutes, startSec, endSec, "PUBLISHED", List.copyOf(questionIds));
        exams.put(exam.id(), exam);
        return exam;
    }

    public int validateDuration(int durationMinutes) {
        if (durationMinutes < 10 || durationMinutes > 120) {
            throw new IllegalArgumentException("Duration must be 10-120");
        }
        return durationMinutes;
    }

    public int validateQuestionCount(int requested, int eligibleCount) {
        if (requested < 1 || requested > 50 || requested > eligibleCount) {
            throw new IllegalArgumentException("Invalid question count");
        }
        return requested;
    }

    // R09: View Available Exams
    public List<Exam> getAvailableExams(long nowSec) {
        return exams.values().stream()
                .filter(e -> "PUBLISHED".equals(e.status()) && nowSec >= e.startSec() && nowSec <= e.endSec())
                .toList();
    }

    // R10 & R11: Start Exam
    public Attempt startExam(int studentId, int examId, long nowSec) {
        Exam exam = exams.get(examId);
        if (exam == null || !"PUBLISHED".equals(exam.status())) throw new IllegalStateException("Exam unavailable");
        if (nowSec < exam.startSec() || nowSec > exam.endSec()) throw new IllegalStateException("Outside availability window");

        boolean alreadyAttempted = attempts.values().stream()
                .anyMatch(a -> a.studentId() == studentId && a.examId() == examId);
        if (alreadyAttempted) throw new IllegalStateException("Attempt limit reached");

        Attempt attempt = new Attempt(nextAttemptId++, examId, studentId, nowSec, null, "ACTIVE", new HashMap<>(), null, null);
        attempts.put(attempt.id(), attempt);
        return attempt;
    }

    // R12: Save Answer
    public void saveAnswer(int studentId, int attemptId, int questionId, int optionIndex) {
        Attempt a = attempts.get(attemptId);
        if (a == null) throw new NoSuchElementException("Attempt not found");
        if (a.studentId() != studentId) throw new SecurityException("Not owner");
        if (!"ACTIVE".equals(a.status())) throw new IllegalStateException("Attempt not active");

        Exam exam = exams.get(a.examId());
        if (!exam.questionIds().contains(questionId)) throw new IllegalArgumentException("Question not in exam");

        Question q = questions.get(questionId);
        if (optionIndex < 0 || optionIndex >= q.options().size()) throw new IllegalArgumentException("Invalid option");

        a.answers().put(questionId, optionIndex);
    }

    // R13: Navigate Between Questions
    public int navigate(int currentPos, int totalQuestions, String direction) {
        if (totalQuestions <= 0 || currentPos < 1 || currentPos > totalQuestions) {
            throw new IllegalArgumentException("Invalid position");
        }
        if ("NEXT".equalsIgnoreCase(direction)) {
            return currentPos < totalQuestions ? currentPos + 1 : currentPos;
        }
        if ("PREV".equalsIgnoreCase(direction)) {
            return currentPos > 1 ? currentPos - 1 : currentPos;
        }
        throw new IllegalArgumentException("Invalid direction");
    }

    // R14 & R16 & R17: Submit Exam & Grade
    public Attempt submitExam(int studentId, int attemptId, long nowSec) {
        Attempt a = attempts.get(attemptId);
        if (a == null) throw new NoSuchElementException("Attempt not found");
        if (a.studentId() != studentId) throw new SecurityException("Not owner");
        if (!"ACTIVE".equals(a.status())) throw new IllegalStateException("Already submitted");

        Exam exam = exams.get(a.examId());
        int earned = 0;
        int total = 0;
        for (int qId : exam.questionIds()) {
            Question q = questions.get(qId);
            total += q.marks();
            Integer chosen = a.answers().get(qId);
            if (chosen != null && chosen == q.correctIndex()) {
                earned += q.marks();
            }
        }
        double percentage = calculatePercentage(earned, total);
        String grade = classifyGrade(percentage);

        Attempt submitted = new Attempt(a.id(), a.examId(), a.studentId(), a.startedSec(), nowSec, "SUBMITTED", a.answers(), percentage, grade);
        attempts.put(attemptId, submitted);
        return submitted;
    }

    // R15: Auto-Submit on Timeout
    public Attempt checkAndAutoSubmit(int studentId, int attemptId, long nowSec) {
        Attempt a = attempts.get(attemptId);
        if (a == null || !"ACTIVE".equals(a.status())) return a;
        Exam exam = exams.get(a.examId());
        long expirySec = a.startedSec() + exam.durationMinutes() * 60L;
        if (nowSec >= expirySec) {
            return submitExam(studentId, attemptId, nowSec);
        }
        return a;
    }

    // R16: Calculate Percentage
    public double calculatePercentage(int earnedMarks, int totalMarks) {
        if (totalMarks <= 0) throw new IllegalArgumentException("Total marks must be > 0");
        if (earnedMarks < 0 || earnedMarks > totalMarks) throw new IllegalArgumentException("Invalid earned marks");
        return (earnedMarks * 100.0) / totalMarks;
    }

    // R17: Classify Grade
    public String classifyGrade(double score) {
        if (score < 0 || score > 100) throw new IllegalArgumentException("Score must be 0..100");
        if (score < 50) return "Fail";
        if (score < 80) return "Good";
        return "Excellent";
    }

    // R18: View Exam Result
    public Attempt viewResult(int studentId, int attemptId) {
        Attempt a = attempts.get(attemptId);
        if (a == null) throw new NoSuchElementException("Attempt not found");
        if (a.studentId() != studentId) throw new SecurityException("Access denied");
        if (!"SUBMITTED".equals(a.status())) throw new IllegalStateException("Result not ready");
        return a;
    }

    // R19: View Exam History (newest first)
    public List<Attempt> viewHistory(int studentId) {
        return attempts.values().stream()
                .filter(a -> a.studentId() == studentId)
                .sorted(Comparator.comparingLong(Attempt::startedSec).reversed())
                .toList();
    }

    // R20: Instructor Result Statistics
    public String getExamStatistics(int instructorId, int examId) {
        Exam exam = exams.get(examId);
        if (exam == null) throw new NoSuchElementException("Exam not found");
        if (exam.instructorId() != instructorId) throw new SecurityException("Access denied");

        List<Attempt> graded = attempts.values().stream()
                .filter(a -> a.examId() == examId && "SUBMITTED".equals(a.status()) && a.percentage() != null)
                .toList();
        if (graded.isEmpty()) return "Count: 0, Average: N/A";

        double avg = graded.stream().mapToDouble(Attempt::percentage).average().orElse(0.0);
        return String.format(Locale.ROOT, "Count: %d, Average: %.2f", graded.size(), avg);
    }

    public long currentEpochSec() {
        return Instant.now().getEpochSecond();
    }
}
