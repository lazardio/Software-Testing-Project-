package exam;

import javax.swing.*;
import java.awt.*;
import java.util.List;

public class AppUI {
    private final ExamSystemService service = new ExamSystemService();
    private ExamSystemService.User currentUser;

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new AppUI().showLogin());
    }

    private void showLogin() {
        JFrame frame = new JFrame("Online Exam System - Login");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(380, 220);
        frame.setLocationRelativeTo(null);

        JTextField emailField = new JTextField("instructor@uni.edu");
        JPasswordField passField = new JPasswordField("Instructor@123");
        JButton loginBtn = new JButton("Login");
        JButton regBtn = new JButton("Register Student");

        JPanel panel = new JPanel(new GridLayout(4, 2, 8, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        panel.add(new JLabel("Email:"));
        panel.add(emailField);
        panel.add(new JLabel("Password:"));
        panel.add(passField);
        panel.add(loginBtn);
        panel.add(regBtn);

        loginBtn.addActionListener(e -> {
            try {
                currentUser = service.login(emailField.getText().trim(), new String(passField.getPassword()));
                frame.dispose();
                if ("INSTRUCTOR".equals(currentUser.role())) {
                    showInstructorMenu();
                } else {
                    showStudentMenu();
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(frame, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        });

        regBtn.addActionListener(e -> {
            String name = JOptionPane.showInputDialog(frame, "Full Name:");
            String email = JOptionPane.showInputDialog(frame, "Email:");
            String pass = JOptionPane.showInputDialog(frame, "Password (8-64 chars):");
            if (name != null && email != null && pass != null) {
                try {
                    service.registerStudent(name, email, pass);
                    JOptionPane.showMessageDialog(frame, "Registered! You can log in now.");
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(frame, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        });

        frame.add(panel);
        frame.setVisible(true);
    }

    private void showInstructorMenu() {
        JFrame frame = new JFrame("Instructor - " + currentUser.name());
        frame.setSize(420, 260);
        frame.setLocationRelativeTo(null);

        JButton addQBtn = new JButton("Add Sample Question");
        JButton createExamBtn = new JButton("Create Exam (Q1)");
        JButton statsBtn = new JButton("View Exam 1 Stats");
        JButton logoutBtn = new JButton("Logout");

        JPanel panel = new JPanel(new GridLayout(4, 1, 10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        panel.add(addQBtn);
        panel.add(createExamBtn);
        panel.add(statsBtn);
        panel.add(logoutBtn);

        addQBtn.addActionListener(e -> {
            try {
                var q = service.addQuestion(currentUser.id(), "2 + 2 = ?", List.of("3", "4", "5"), 1, 10);
                JOptionPane.showMessageDialog(frame, "Added Question ID: " + q.id());
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(frame, ex.getMessage());
            }
        });

        createExamBtn.addActionListener(e -> {
            try {
                long now = service.currentEpochSec();
                var exam = service.createExam(currentUser.id(), "Midterm", 30, now - 60, now + 3600, List.of(1));
                JOptionPane.showMessageDialog(frame, "Created Exam ID: " + exam.id());
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(frame, ex.getMessage());
            }
        });

        statsBtn.addActionListener(e -> {
            try {
                JOptionPane.showMessageDialog(frame, service.getExamStatistics(currentUser.id(), 1));
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(frame, ex.getMessage());
            }
        });

        logoutBtn.addActionListener(e -> {
            frame.dispose();
            showLogin();
        });

        frame.add(panel);
        frame.setVisible(true);
    }

    private void showStudentMenu() {
        JFrame frame = new JFrame("Student - " + currentUser.name());
        frame.setSize(420, 260);
        frame.setLocationRelativeTo(null);

        JButton takeBtn = new JButton("Start & Submit Exam 1");
        JButton historyBtn = new JButton("View History");
        JButton logoutBtn = new JButton("Logout");

        JPanel panel = new JPanel(new GridLayout(3, 1, 10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        panel.add(takeBtn);
        panel.add(historyBtn);
        panel.add(logoutBtn);

        takeBtn.addActionListener(e -> {
            try {
                long now = service.currentEpochSec();
                var attempt = service.startExam(currentUser.id(), 1, now);
                service.saveAnswer(currentUser.id(), attempt.id(), 1, 1);
                var res = service.submitExam(currentUser.id(), attempt.id(), now + 10);
                JOptionPane.showMessageDialog(frame, "Score: " + res.percentage() + "% (" + res.classification() + ")");
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(frame, ex.getMessage());
            }
        });

        historyBtn.addActionListener(e -> {
            var list = service.viewHistory(currentUser.id());
            JOptionPane.showMessageDialog(frame, "Attempts count: " + list.size());
        });

        logoutBtn.addActionListener(e -> {
            frame.dispose();
            showLogin();
        });

        frame.add(panel);
        frame.setVisible(true);
    }
}
