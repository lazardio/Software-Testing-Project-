package exam;

import java.util.List;

public class SimpleTestRunner {
    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) {
        testR01_R02_Auth();
        testR03_R05_Questions();
        testR06_R08_ExamRules();
        testR09_R11_AvailabilityAndStart();
        testR12_R13_AnswerAndNavigate();
        testR14_R15_SubmitAndTimeout();
        testR16_R17_ScoringAndClassification();
        testR18_R20_ResultsHistoryStats();

        System.out.println("====================================");
        System.out.println("TOTAL PASSED: " + passed + " | FAILED: " + failed);
        System.out.println("====================================");
        if (failed > 0) System.exit(1);
    }

    private static void check(String name, boolean condition) {
        if (condition) {
            passed++;
            System.out.println("[PASS] " + name);
        } else {
            failed++;
            System.out.println("[FAIL] " + name);
        }
    }

    private static void checkThrows(String name, Class<? extends Throwable> expected, Runnable action) {
        try {
            action.run();
            failed++;
            System.out.println("[FAIL] " + name + " (expected exception)");
        } catch (Throwable t) {
            if (expected.isInstance(t)) {
                passed++;
                System.out.println("[PASS] " + name);
            } else {
                failed++;
                System.out.println("[FAIL] " + name + " (got " + t.getClass().getSimpleName() + ")");
            }
        }
    }

    private static void testR01_R02_Auth() {
        ExamSystemService s = new ExamSystemService();
        var user = s.registerStudent("Joud", "joud@uni.edu", "Pass@123");
        check("R01 valid registration", "STUDENT".equals(user.role()));
        checkThrows("R01 duplicate email", IllegalStateException.class,
                () -> s.registerStudent("Joud2", "joud@uni.edu", "Pass@123"));
        checkThrows("R01 name 1 char rejected", IllegalArgumentException.class,
                () -> s.registerStudent("A", "a@uni.edu", "Pass@123"));
        checkThrows("R01 password 7 chars rejected", IllegalArgumentException.class,
                () -> s.registerStudent("Ali", "ali@uni.edu", "1234567"));

        var logged = s.login("joud@uni.edu", "Pass@123");
        check("R02 valid login", logged.id() == user.id());
        checkThrows("R02 wrong password", SecurityException.class,
                () -> s.login("joud@uni.edu", "WrongPass"));
    }

    private static void testR03_R05_Questions() {
        ExamSystemService s = new ExamSystemService();
        var q = s.addQuestion(1, "2+2?", List.of("3", "4"), 1, 10);
        check("R03 add valid question", q.id() == 1);
        checkThrows("R03 1 option rejected", IllegalArgumentException.class,
                () -> s.addQuestion(1, "Q?", List.of("Only1"), 0, 5));

        var edited = s.editQuestion(1, q.id(), "2+2=?", List.of("3", "4", "5"), 1, 20);
        check("R04 edit question", edited.marks() == 20);
        check("R05 delete unused question", s.deleteQuestion(1, q.id()));
    }

    private static void testR06_R08_ExamRules() {
        ExamSystemService s = new ExamSystemService();
        var q = s.addQuestion(1, "Q1?", List.of("A", "B"), 0, 10);
        long now = 1_700_000_000L;

        var exam = s.createExam(1, "Midterm", 10, now - 60, now + 3600, List.of(q.id()));
        check("R06 create exam", exam.id() == 1);
        check("R07 duration 10 valid", s.validateDuration(10) == 10);
        check("R07 duration 120 valid", s.validateDuration(120) == 120);
        checkThrows("R07 duration 9 rejected", IllegalArgumentException.class, () -> s.validateDuration(9));
        checkThrows("R07 duration 121 rejected", IllegalArgumentException.class, () -> s.validateDuration(121));

        check("R08 question count 1 valid", s.validateQuestionCount(1, 5) == 1);
        checkThrows("R08 question count 0 rejected", IllegalArgumentException.class, () -> s.validateQuestionCount(0, 5));
        checkThrows("R08 question count > available rejected", IllegalArgumentException.class, () -> s.validateQuestionCount(6, 5));
        checkThrows("R05 delete question in active exam blocked", IllegalStateException.class, () -> s.deleteQuestion(1, q.id()));
    }

    private static void testR09_R11_AvailabilityAndStart() {
        ExamSystemService s = new ExamSystemService();
        var q = s.addQuestion(1, "Q?", List.of("A", "B"), 0, 10);
        long start = 1_700_000_000L;
        long end = start + 1000;
        var exam = s.createExam(1, "Quiz", 15, start, end, List.of(q.id()));
        var st = s.registerStudent("Sara", "sara@uni.edu", "Secret@12");

        check("R09 visible inside window", s.getAvailableExams(start).size() == 1);
        check("R09 hidden after window", s.getAvailableExams(end + 1).isEmpty());
        checkThrows("R11 late start rejected", IllegalStateException.class,
                () -> s.startExam(st.id(), exam.id(), end + 1));

        var attempt = s.startExam(st.id(), exam.id(), start);
        check("R10 start exam valid", "ACTIVE".equals(attempt.status()));
        checkThrows("R10 second attempt blocked", IllegalStateException.class,
                () -> s.startExam(st.id(), exam.id(), start + 5));
    }

    private static void testR12_R13_AnswerAndNavigate() {
        ExamSystemService s = new ExamSystemService();
        var q = s.addQuestion(1, "Q?", List.of("A", "B"), 0, 10);
        long now = 1_700_000_000L;
        var exam = s.createExam(1, "Quiz", 15, now - 10, now + 1000, List.of(q.id()));
        var st = s.registerStudent("Omar", "omar@uni.edu", "Secret@12");
        var attempt = s.startExam(st.id(), exam.id(), now);

        s.saveAnswer(st.id(), attempt.id(), q.id(), 0);
        check("R12 save valid answer", attempt.answers().get(q.id()) == 0);
        checkThrows("R12 invalid option rejected", IllegalArgumentException.class,
                () -> s.saveAnswer(st.id(), attempt.id(), q.id(), 5));

        check("R13 next stays at last", s.navigate(1, 1, "NEXT") == 1);
        check("R13 prev stays at first", s.navigate(1, 1, "PREV") == 1);
    }

    private static void testR14_R15_SubmitAndTimeout() {
        ExamSystemService s = new ExamSystemService();
        var q = s.addQuestion(1, "Q?", List.of("A", "B"), 0, 10);
        long start = 1_700_000_000L;
        var exam = s.createExam(1, "Timed", 10, start - 10, start + 5000, List.of(q.id()));
        var st = s.registerStudent("Lina", "lina@uni.edu", "Secret@12");
        var attempt = s.startExam(st.id(), exam.id(), start);

        var active = s.checkAndAutoSubmit(st.id(), attempt.id(), start + 599);
        check("R15 not expired stays active", "ACTIVE".equals(active.status()));

        var auto = s.checkAndAutoSubmit(st.id(), attempt.id(), start + 600);
        check("R15 expired auto-submits", "SUBMITTED".equals(auto.status()));
        checkThrows("R14 duplicate submit rejected", IllegalStateException.class,
                () -> s.submitExam(st.id(), attempt.id(), start + 610));
    }

    private static void testR16_R17_ScoringAndClassification() {
        ExamSystemService s = new ExamSystemService();
        check("R16 5/10 = 50%", s.calculatePercentage(5, 10) == 50.0);
        checkThrows("R16 total 0 rejected", IllegalArgumentException.class, () -> s.calculatePercentage(0, 0));

        check("R17 0 -> Fail", "Fail".equals(s.classifyGrade(0)));
        check("R17 49.99 -> Fail", "Fail".equals(s.classifyGrade(49.99)));
        check("R17 50 -> Good", "Good".equals(s.classifyGrade(50)));
        check("R17 79.99 -> Good", "Good".equals(s.classifyGrade(79.99)));
        check("R17 80 -> Excellent", "Excellent".equals(s.classifyGrade(80)));
        check("R17 100 -> Excellent", "Excellent".equals(s.classifyGrade(100)));
        checkThrows("R17 -0.01 rejected", IllegalArgumentException.class, () -> s.classifyGrade(-0.01));
        checkThrows("R17 100.01 rejected", IllegalArgumentException.class, () -> s.classifyGrade(100.01));
    }

    private static void testR18_R20_ResultsHistoryStats() {
        ExamSystemService s = new ExamSystemService();
        var q = s.addQuestion(1, "Q?", List.of("A", "B"), 0, 10);
        long now = 1_700_000_000L;
        var exam = s.createExam(1, "Final", 20, now - 10, now + 1000, List.of(q.id()));
        var st1 = s.registerStudent("S1", "s1@uni.edu", "Secret@12");
        var st2 = s.registerStudent("S2", "s2@uni.edu", "Secret@12");

        var attempt = s.startExam(st1.id(), exam.id(), now);
        s.saveAnswer(st1.id(), attempt.id(), q.id(), 0);
        s.submitExam(st1.id(), attempt.id(), now + 20);

        check("R18 owner views result", s.viewResult(st1.id(), attempt.id()).percentage() == 100.0);
        checkThrows("R18 other student blocked", SecurityException.class,
                () -> s.viewResult(st2.id(), attempt.id()));

        check("R19 history has 1 attempt", s.viewHistory(st1.id()).size() == 1);
        check("R19 empty history", s.viewHistory(st2.id()).isEmpty());

        check("R20 stats count and avg", s.getExamStatistics(1, exam.id()).contains("Count: 1, Average: 100.00"));
    }
}