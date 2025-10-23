import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionListener;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.List;
import java.util.ArrayList;
import java.util.stream.Collectors;

// --- 1. MAIN APPLICATION CLASS (Equivalent to 'App' component) ---
public class OnlineExamSystem extends JFrame {

    // --- STATIC INNER DATA STRUCTURES AND UTILITIES (Modeled after React State/Data) ---

    // Roles enum
    static enum Role {
        ADMIN("Admin"),
        INSTRUCTOR("Instructor"),
        STUDENT("Student");

        private final String display;
        Role(String display) { this.display = display; }
        public String getDisplay() { return display; }
    }

    // Simple Test class
    static class Test {
        String testId;
        String testTitle;
        int durationMins;
        String instructorId;
        List<Question> questionList;
        boolean isScheduled = true;

        public Test(String id, String title, int duration, String instId, List<Question> questions) {
            this.testId = id;
            this.testTitle = title;
            this.durationMins = duration;
            this.instructorId = instId;
            this.questionList = questions;
        }
    }

    // Simple Question class
    static class Question {
        String questionId;
        String questionText;
        String[] options;
        int correctOptionIndex;

        public Question(String id, String text, String[] options, int correctIndex) {
            this.questionId = id;
            this.questionText = text;
            this.options = options;
            this.correctOptionIndex = correctIndex;
        }
    }

    // Simple Result class
    static class Result {
        String resultId;
        String testId;
        String testTitle;
        String studentId;
        int score;
        int totalQuestions;
        String submissionTime;
        Map<String, Integer> submittedAnswers;

        public Result(String id, String tId, String tTitle, String sId, int scr, int tQues, Map<String, Integer> sAns) {
            this.resultId = id;
            this.testId = tId;
            this.testTitle = tTitle;
            this.studentId = sId;
            this.score = scr;
            this.totalQuestions = tQues;
            this.submittedAnswers = sAns;
            this.submissionTime = new java.util.Date().toString();
        }
    }

    // Utility class
    static class TimeUtil {
        public static String formatTime(long ms) {
            long totalSeconds = ms / 1000;
            long minutes = totalSeconds / 60;
            long seconds = totalSeconds % 60;
            return String.format("%02d:%02d", minutes, seconds);
        }
    }

    // --- INSTANCE STATE VARIABLES ---
    private Role currentRole = null;
    private String currentUserId = UUID.randomUUID().toString();
    private Test activeTest = null;

    private JPanel mainContentPanel;
    private CardLayout mainCardLayout;

    // Maps view names to their corresponding JPanels for easy switching and tracking
    private Map<String, JPanel> viewPanels = new HashMap<>();

    // Simulated Database Storage (In-Memory for this example)
    private final List<Test> testRepo = new ArrayList<>();
    private final List<Result> resultRepo = new ArrayList<>();

    // Constructor - Sets up the entire UI
    public OnlineExamSystem() {
        setTitle("*Exam **S*ystem (Swing)");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1200, 800);
        setLocationRelativeTo(null);

        initializeMockData();

        // Use a BorderLayout for the main JFrame to hold Header, Sidebar, and Content
        setLayout(new BorderLayout());

        // 1. Header (Top)
        add(createHeader(), BorderLayout.NORTH);

        // 2. Main Content Area (Center) - Uses CardLayout for views
        mainCardLayout = new CardLayout();
        mainContentPanel = new JPanel(mainCardLayout);
        add(mainContentPanel, BorderLayout.CENTER);

        // 3. Sidebar (West) - Will be updated dynamically on login
        add(createSidebar(), BorderLayout.WEST);

        // Add all main views to the CardLayout
        viewPanels.put("login", createLoginScreen());
        viewPanels.put("dashboard", createDashboardPanel());
        viewPanels.put("createTest", createTestCreator());
        viewPanels.put("takeTest", new JPanel()); // Placeholder, dynamically created
        viewPanels.put("viewReports", createResultsViewer(false));
        viewPanels.put("myScores", createResultsViewer(true));

        viewPanels.forEach((name, panel) -> mainContentPanel.add(panel, name));

        // Initial View
        setView("login");

        setVisible(true);
    }

    // --- MOCK DATABASE AND AUTHENTICATION ---

    private void initializeMockData() {
        // Mock Questions
        List<Question> qList1 = List.of(
                new Question(UUID.randomUUID().toString(), "What is the capital of France?", new String[]{"Berlin", "Paris", "Rome", "Madrid"}, 1),
                new Question(UUID.randomUUID().toString(), "Which language is this code written in?", new String[]{"Python", "JavaScript", "Java", "C++"}, 2)
        );
        // Mock Tests (Instructor: 12345)
        testRepo.add(new Test(UUID.randomUUID().toString(), "Intro to Programming Test", 30, "123456789012345678901234", qList1));
    }

    private void saveTestToDB(Test test) {
        testRepo.add(test);
        JOptionPane.showMessageDialog(this, "Test '" + test.testTitle + "' saved successfully (Mock DB).", "Success", JOptionPane.INFORMATION_MESSAGE);
    }

    private void saveResultToDB(Result result) {
        resultRepo.add(result);
    }

    // --- NAVIGATION AND ROLE ACTIONS ---

    private void setView(String viewName) {
        // Handle dynamic view loading (like Test Taker and Creator)
        if (viewName.equals("takeTest")) {
            if (activeTest == null) {
                setView("dashboard");
                return;
            }
            // Remove old taker panel and add new one
            mainContentPanel.remove(viewPanels.get("takeTest"));
            viewPanels.put("takeTest", createTestTaker());
            mainContentPanel.add(viewPanels.get("takeTest"), "takeTest");
        } else if (viewName.equals("createTest")) {
            // Re-create creator to reset form state
            mainContentPanel.remove(viewPanels.get("createTest"));
            viewPanels.put("createTest", createTestCreator());
            mainContentPanel.add(viewPanels.get("createTest"), "createTest");
        } else if (viewName.equals("dashboard")) {
            // Re-create dashboard to refresh test lists
            mainContentPanel.remove(viewPanels.get("dashboard"));
            viewPanels.put("dashboard", createDashboardPanel());
            mainContentPanel.add(viewPanels.get("dashboard"), "dashboard");
        } else if (viewName.equals("viewReports")) {
            mainContentPanel.remove(viewPanels.get("viewReports"));
            viewPanels.put("viewReports", createResultsViewer(false));
            mainContentPanel.add(viewPanels.get("viewReports"), "viewReports");
        } else if (viewName.equals("myScores")) {
            mainContentPanel.remove(viewPanels.get("myScores"));
            viewPanels.put("myScores", createResultsViewer(true));
            mainContentPanel.add(viewPanels.get("myScores"), "myScores");
        }

        mainCardLayout.show(mainContentPanel, viewName);

        // Ensure the sidebar updates its visibility/buttons based on the new role
        // Need to explicitly repaint/revalidate the sidebar as we're not rebuilding the whole frame
        ((JPanel)this.getContentPane().getComponent(2)).removeAll();
        ((JPanel)this.getContentPane().getComponent(2)).add(createSidebarContent());
        ((JPanel)this.getContentPane().getComponent(2)).revalidate();
        ((JPanel)this.getContentPane().getComponent(2)).repaint();
    }

    private void handleRoleSelection(Role role) {
        currentRole = role;
        // Mock user ID change based on role for distinction in reports
        currentUserId = role == Role.INSTRUCTOR ? "123456789012345678901234" : UUID.randomUUID().toString();
        setView("dashboard");
    }

    private void handleLogout() {
        currentRole = null;
        currentUserId = UUID.randomUUID().toString();
        activeTest = null;
        setView("login");
    }

    // --- SHARED UI COMPONENTS ---

    private JPanel createHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Color.WHITE);
        header.setBorder(BorderFactory.createEmptyBorder(10, 20, 10, 20));

        JLabel titleLabel = new JLabel("Exam System");
        titleLabel.setFont(new Font("SansSerif", Font.BOLD, 28));
        titleLabel.setForeground(new Color(79, 70, 229));
        header.add(titleLabel, BorderLayout.WEST);

        return header;
    }

    private JPanel createSidebar() {
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setPreferredSize(new Dimension(180, 0));
        sidebar.add(createSidebarContent(), BorderLayout.CENTER);
        return sidebar;
    }

    private JPanel createSidebarContent() {
        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBackground(new Color(55, 65, 81)); // Gray-700
        content.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // Add User Info
        JLabel userInfo = new JLabel("<html><center><font color='white' size='4'>ID: " + currentUserId.substring(0, 8) + "...<br>Role: " + (currentRole != null ? currentRole.getDisplay() : "N/A") + "</font></center></html>");
        userInfo.setAlignmentX(Component.CENTER_ALIGNMENT);
        content.add(userInfo);
        content.add(Box.createVerticalStrut(20));

        // Nav Buttons
        content.add(createSidebarButton("Dashboard", "dashboard"));
        if (currentRole == Role.INSTRUCTOR || currentRole == Role.ADMIN) {
            content.add(createSidebarButton("Create Test", "createTest"));
            content.add(createSidebarButton("View Reports", "viewReports"));
        }
        if (currentRole == Role.STUDENT || currentRole == Role.ADMIN) {
            content.add(createSidebarButton("My Scores", "myScores"));
        }

        content.add(Box.createVerticalGlue()); // Push logout to bottom

        // Logout Button
        JButton logoutButton = new JButton("Exit/Logout");
        logoutButton.setBackground(new Color(239, 68, 68));
        logoutButton.setForeground(Color.WHITE);
        logoutButton.setFocusPainted(false);
        logoutButton.setAlignmentX(Component.CENTER_ALIGNMENT);
        logoutButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        logoutButton.addActionListener(e -> handleLogout());
        content.add(logoutButton);

        return content;
    }

    private JButton createSidebarButton(String label, String viewName) {
        JButton button = new JButton(label);
        button.addActionListener(e -> setView(viewName));
        button.setFocusPainted(false);
        button.setBackground(new Color(79, 70, 229));
        button.setForeground(Color.WHITE);
        button.setFont(new Font("SansSerif", Font.BOLD, 14));
        button.setAlignmentX(Component.CENTER_ALIGNMENT);
        button.setMaximumSize(new Dimension(Integer.MAX_VALUE, 50));
        button.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        button.setMargin(new Insets(10, 10, 10, 10));
        return button;
    }

    // --- VIEW COMPONENTS ---

    // Login/Role Selection Screen
    private JPanel createLoginScreen() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(new Color(249, 250, 251));

        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(BorderFactory.createEmptyBorder(30, 30, 30, 30));
        card.setBackground(Color.WHITE);
        card.setPreferredSize(new Dimension(450, 480));

        JLabel title = new JLabel("Exam System");
        title.setFont(new Font("SansSerif", Font.BOLD, 36));
        title.setForeground(new Color(79, 70, 229));
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(title);
        card.add(Box.createVerticalStrut(20));

        JLabel prompt = new JLabel("Please select your role to access the platform.");
        prompt.setAlignmentX(Component.CENTER_ALIGNMENT);
        prompt.setForeground(Color.GRAY);
        card.add(prompt);
        card.add(Box.createVerticalStrut(30));

        for (Role role : Role.values()) {
            JButton roleButton = new JButton("Log in as " + role.getDisplay());
            roleButton.setAlignmentX(Component.CENTER_ALIGNMENT);
            roleButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 55));
            roleButton.setFont(new Font("SansSerif", Font.BOLD, 18));
            roleButton.setFocusPainted(false);
            roleButton.addActionListener(e -> handleRoleSelection(role));

            Color color;
            if (role == Role.STUDENT) color = new Color(79, 70, 229);
            else if (role == Role.INSTRUCTOR) color = new Color(16, 185, 129);
            else color = new Color(245, 158, 11);

            roleButton.setBackground(color);
            roleButton.setForeground(Color.WHITE);

            card.add(roleButton);
            card.add(Box.createVerticalStrut(15));
        }

        JLabel userIdLabel = new JLabel("Current User ID: " + currentUserId.substring(0, 12) + "...");
        userIdLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        userIdLabel.setFont(new Font("Monospaced", Font.PLAIN, 10));
        userIdLabel.setForeground(Color.LIGHT_GRAY);
        card.add(Box.createVerticalGlue());
        card.add(userIdLabel);

        panel.add(card);
        return panel;
    }

    // Dashboard
    private JPanel createDashboardPanel() {
        JPanel dashboardPanel = new JPanel(new BorderLayout());
        dashboardPanel.setBorder(BorderFactory.createEmptyBorder(30, 30, 30, 30));
        dashboardPanel.setBackground(new Color(249, 250, 251));

        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBackground(new Color(249, 250, 251));

        JLabel welcome = new JLabel("Welcome back, " + (currentRole != null ? currentRole.getDisplay() : "User") + "!");
        welcome.setFont(new Font("SansSerif", Font.BOLD, 32));
        content.add(welcome);
        content.add(Box.createVerticalStrut(30));

        JPanel mainArea = new JPanel(new GridLayout(1, 2, 30, 0));
        mainArea.setBackground(new Color(249, 250, 251));

        // Filter tests for student view (scheduled and not yet taken)
        List<Test> studentTests = testRepo.stream()
                .filter(t -> t.isScheduled && resultRepo.stream().noneMatch(r -> r.studentId.equals(currentUserId) && r.testId.equals(t.testId)))
                .collect(Collectors.toList());

        // Filter tests for instructor view (created by this user)
        List<Test> instructorTests = testRepo.stream()
                .filter(t -> t.instructorId.equals(currentUserId))
                .collect(Collectors.toList());

        boolean isAdmin = currentRole == Role.ADMIN;
        boolean isInstructor = currentRole == Role.INSTRUCTOR || isAdmin;
        boolean isStudent = currentRole == Role.STUDENT || isAdmin;

        // Ensure proper layout for various role combinations
        if (isStudent && isInstructor) {
            mainArea.add(createAvailableTestsPanel(studentTests));
            mainArea.add(createManagedTestsPanel(instructorTests));
        } else if (isStudent) {
            mainArea.add(createAvailableTestsPanel(studentTests));
        } else if (isInstructor) {
            mainArea.add(createManagedTestsPanel(instructorTests));
        } else {
            // Handle case where no specific role is matched (e.g. Admin view with full access to data)
            mainArea.add(createAvailableTestsPanel(studentTests));
            mainArea.add(createManagedTestsPanel(instructorTests));
        }


        content.add(mainArea);
        dashboardPanel.add(content, BorderLayout.NORTH);
        return dashboardPanel;
    }

    private JPanel createAvailableTestsPanel(List<Test> tests) {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(Color.WHITE);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(79, 70, 229), 4),
                BorderFactory.createEmptyBorder(15, 15, 15, 15)
        ));

        JLabel title = new JLabel("Tests Ready to Start");
        title.setFont(new Font("SansSerif", Font.BOLD, 22));
        title.setForeground(new Color(55, 65, 81));
        panel.add(title);
        panel.add(Box.createVerticalStrut(15));

        if (tests.isEmpty()) {
            panel.add(new JLabel("No new tests currently scheduled."));
        } else {
            for (Test test : tests) {
                JPanel testItem = new JPanel(new BorderLayout(15, 0));
                testItem.setBackground(new Color(243, 244, 246));
                testItem.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

                JLabel testInfo = new JLabel("<html><b>" + test.testTitle + "</b><br>Duration: " + test.durationMins + " minutes</html>");
                testItem.add(testInfo, BorderLayout.CENTER);

                JButton startButton = new JButton("Start Test");
                startButton.setBackground(new Color(79, 70, 229));
                startButton.setForeground(Color.WHITE);
                startButton.setFocusPainted(false);
                startButton.addActionListener(e -> {
                    activeTest = test;
                    setView("takeTest");
                });
                testItem.add(startButton, BorderLayout.EAST);

                panel.add(testItem);
                panel.add(Box.createVerticalStrut(8));
            }
        }

        return panel;
    }

    private JPanel createManagedTestsPanel(List<Test> tests) {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(Color.WHITE);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(16, 185, 129), 4),
                BorderFactory.createEmptyBorder(15, 15, 15, 15)
        ));

        JLabel title = new JLabel("Managed Tests");
        title.setFont(new Font("SansSerif", Font.BOLD, 22));
        title.setForeground(new Color(55, 65, 81));
        panel.add(title);
        panel.add(Box.createVerticalStrut(15));

        if (tests.isEmpty()) {
            panel.add(new JLabel("No managed tests found."));
        } else {
            for (Test test : tests) {
                JLabel testInfo = new JLabel(String.format(
                        "<html><b>%s</b><br><small>%d Questions | Status: %s</small></html>",
                        test.testTitle,
                        test.questionList.size(),
                        test.isScheduled ? "Scheduled" : "Draft"
                ));
                testInfo.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
                testInfo.setBackground(new Color(243, 244, 246));
                testInfo.setOpaque(true);
                panel.add(testInfo);
                panel.add(Box.createVerticalStrut(5));
            }
        }

        return panel;
    }

    // --- Helper for TestCreator to build/refresh the question list ---
    private void buildQuestionsUI(JPanel questionsListPanel, List<Question> currentQuestions, Runnable refreshAction) {
        questionsListPanel.removeAll();
        for (int i = 0; i < currentQuestions.size(); i++) {
            final int qIndex = i;
            Question q = currentQuestions.get(i);

            JPanel qPanel = new JPanel(new BorderLayout(5, 5));
            qPanel.setBorder(BorderFactory.createTitledBorder(BorderFactory.createLineBorder(Color.GRAY), "Question " + (i + 1)));
            qPanel.setBackground(Color.WHITE);

            // Question Text Area
            JTextArea qText = new JTextArea(q.questionText, 3, 40);
            qText.setBorder(BorderFactory.createLineBorder(Color.LIGHT_GRAY));
            qText.setLineWrap(true);
            qText.setWrapStyleWord(true);
            qText.addFocusListener(new java.awt.event.FocusAdapter() {
                public void focusLost(java.awt.event.FocusEvent evt) {
                    q.questionText = qText.getText();
                }
            });
            qPanel.add(new JScrollPane(qText), BorderLayout.NORTH);

            // Options and Radio Buttons
            JPanel optionsPanel = new JPanel(new GridLayout(2, 2, 10, 10));
            ButtonGroup group = new ButtonGroup();

            for (int oIndex = 0; oIndex < q.options.length; oIndex++) {
                final int optionIndex = oIndex;
                JPanel optionContainer = new JPanel(new BorderLayout(5, 0));
                optionContainer.setBackground(Color.WHITE);
                JRadioButton radio = new JRadioButton("Correct", q.correctOptionIndex == oIndex);

                radio.addActionListener(e -> q.correctOptionIndex = optionIndex);
                group.add(radio);
                optionContainer.add(radio, BorderLayout.WEST);

                JTextField optionField = new JTextField(q.options[oIndex]);
                optionField.addFocusListener(new java.awt.event.FocusAdapter() {
                    public void focusLost(java.awt.event.FocusEvent evt) {
                        q.options[optionIndex] = optionField.getText();
                    }
                });
                optionContainer.add(optionField, BorderLayout.CENTER);
                optionsPanel.add(optionContainer);
            }
            qPanel.add(optionsPanel, BorderLayout.CENTER);

            // Remove Button
            JButton removeButton = new JButton("Remove Question");
            removeButton.setForeground(Color.RED);
            removeButton.setFocusPainted(false);
            removeButton.setEnabled(currentQuestions.size() > 1);
            removeButton.addActionListener(e -> {
                currentQuestions.remove(qIndex);
                refreshAction.run();
            });
            JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
            btnPanel.add(removeButton);
            btnPanel.setBackground(Color.WHITE);
            qPanel.add(btnPanel, BorderLayout.SOUTH);

            questionsListPanel.add(qPanel);
            questionsListPanel.add(Box.createVerticalStrut(15));
        }
        questionsListPanel.revalidate();
        questionsListPanel.repaint();
    }

    // Test Creation Screen
    private JPanel createTestCreator() {
        JPanel creatorPanel = new JPanel(new BorderLayout(20, 20));
        creatorPanel.setBorder(BorderFactory.createEmptyBorder(30, 30, 30, 30));
        creatorPanel.setBackground(new Color(249, 250, 251));

        if (currentRole != Role.INSTRUCTOR && currentRole != Role.ADMIN) {
            creatorPanel.add(new JLabel("Access Denied. Only Instructors can create tests."), BorderLayout.CENTER);
            return creatorPanel;
        }

        // --- Test Creator State (Local Variables) ---
        JTextField titleField = new JTextField(30);
        JSpinner durationSpinner = new JSpinner(new SpinnerNumberModel(30, 5, 180, 5));
        JCheckBox scheduledCheckbox = new JCheckBox("Schedule Immediately", true);
        JPanel questionsListPanel = new JPanel();
        questionsListPanel.setLayout(new BoxLayout(questionsListPanel, BoxLayout.Y_AXIS));
        JScrollPane scrollPane = new JScrollPane(questionsListPanel);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);

        List<Question> currentQuestions = new ArrayList<>();
        currentQuestions.add(new Question(UUID.randomUUID().toString(), "", new String[]{"", "", "", ""}, 0));

        // Runnable implementation for refreshing the UI (must be effectively final for use inside ActionListeners)
        final Runnable refreshQuestions = new Runnable() {
            @Override
            public void run() {
                buildQuestionsUI(questionsListPanel, currentQuestions, this);
            }
        };

        refreshQuestions.run(); // Initial render

        // --- Layout for Creator Panel ---
        JPanel innerPanel = new JPanel(new BorderLayout(10, 10));
        innerPanel.setBackground(Color.WHITE);
        innerPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        // Top Controls Panel
        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT, 20, 10));
        controls.setBackground(new Color(249, 250, 251));
        controls.add(new JLabel("Title:"));
        controls.add(titleField);
        controls.add(new JLabel("Duration (min):"));
        controls.add(durationSpinner);
        controls.add(scheduledCheckbox);

        // Save Button
        JButton saveButton = new JButton("Save and Schedule Test");
        saveButton.setBackground(new Color(16, 185, 129));
        saveButton.setForeground(Color.WHITE);
        saveButton.setFont(new Font("SansSerif", Font.BOLD, 16));
        saveButton.setFocusPainted(false);
        saveButton.setPreferredSize(new Dimension(300, 50));

        saveButton.addActionListener(e -> {
            boolean isValid = true;
            if (titleField.getText().trim().isEmpty()) {
                isValid = false;
            }
            for(Question q : currentQuestions) {
                if (q.questionText.trim().isEmpty() || q.options[q.correctOptionIndex].trim().isEmpty()) {
                    isValid = false;
                    break;
                }
            }
            if (!isValid) {
                JOptionPane.showMessageDialog(this, "Please ensure the test has a title and all questions have text and a valid correct option.", "Validation Error", JOptionPane.ERROR_MESSAGE);
                return;
            }

            Test newTest = new Test(
                    UUID.randomUUID().toString(),
                    titleField.getText(),
                    (Integer) durationSpinner.getValue(),
                    currentUserId,
                    new ArrayList<>(currentQuestions)
            );
            newTest.isScheduled = scheduledCheckbox.isSelected();

            saveTestToDB(newTest);
            setView("createTest"); // Re-render to clear the form
        });

        // Add Question Button
        JButton addQuestionButton = new JButton("Add New Question");
        addQuestionButton.setFocusPainted(false);
        addQuestionButton.addActionListener(e -> {
            currentQuestions.add(new Question(UUID.randomUUID().toString(), "", new String[]{"", "", "", ""}, 0));
            refreshQuestions.run();
        });

        JPanel bottomPanel = new JPanel(new BorderLayout(10, 10));
        bottomPanel.add(addQuestionButton, BorderLayout.WEST);
        bottomPanel.add(saveButton, BorderLayout.EAST);

        innerPanel.add(controls, BorderLayout.NORTH);
        innerPanel.add(scrollPane, BorderLayout.CENTER);
        innerPanel.add(bottomPanel, BorderLayout.SOUTH);

        creatorPanel.add(innerPanel, BorderLayout.CENTER);
        return creatorPanel;
    }

    // Test Taker Screen
    private JPanel createTestTaker() {
        JPanel takerPanel = new JPanel(new BorderLayout());
        takerPanel.setBorder(BorderFactory.createEmptyBorder(30, 30, 30, 30));

        if (activeTest == null) {
            return new JPanel();
        }

        // --- Test Taker State (Local Variables) ---
        Map<String, Integer> answers = new HashMap<>();
        Map<String, Boolean> bookmarks = new HashMap<>();
        final long startTime = System.currentTimeMillis();
        final long durationMs = (long) activeTest.durationMins * 60 * 1000;

        // Shuffle questions
        List<Question> shuffledQuestions = new ArrayList<>(activeTest.questionList);
        java.util.Collections.shuffle(shuffledQuestions);

        // UI Components
        JLabel timerLabel = new JLabel(TimeUtil.formatTime(durationMs));
        timerLabel.setFont(new Font("Monospaced", Font.BOLD, 28));
        timerLabel.setForeground(new Color(79, 70, 229));

        // Timer Logic (Swing Timer)
        Timer timer = new Timer(1000, null);

        ActionListener timerListener = new ActionListener() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                long elapsed = System.currentTimeMillis() - startTime;
                long remaining = durationMs - elapsed;

                if (remaining <= 0) {
                    ((Timer)e.getSource()).stop();
                    timerLabel.setText(TimeUtil.formatTime(0));
                    handleSubmitTest(answers, shuffledQuestions, true);
                    return;
                }

                timerLabel.setText(TimeUtil.formatTime(remaining));
                timerLabel.setForeground(remaining <= 60000 ? Color.RED : new Color(79, 70, 229));
            }
        };

        timer.addActionListener(timerListener);
        timer.start();

        // Header Panel (Title and Timer)
        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        headerPanel.setBackground(Color.WHITE);

        JLabel title = new JLabel(activeTest.testTitle);
        title.setFont(new Font("SansSerif", Font.BOLD, 24));
        headerPanel.add(title, BorderLayout.WEST);
        headerPanel.add(timerLabel, BorderLayout.EAST);
        takerPanel.add(headerPanel, BorderLayout.NORTH);

        // Questions Panel
        JPanel questionsContainer = new JPanel();
        questionsContainer.setLayout(new BoxLayout(questionsContainer, BoxLayout.Y_AXIS));

        for (int i = 0; i < shuffledQuestions.size(); i++) {
            Question q = shuffledQuestions.get(i);

            JPanel qPanel = new JPanel(new BorderLayout(5, 5));
            qPanel.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(Color.LIGHT_GRAY),
                    BorderFactory.createEmptyBorder(15, 15, 15, 15)
            ));
            qPanel.setBackground(Color.WHITE);

            // Question Text and Bookmark Button
            JPanel qHeader = new JPanel(new BorderLayout());
            qHeader.setBackground(Color.WHITE);
            JLabel qTextLabel = new JLabel(String.format("<html><b>%d. %s</b></html>", i + 1, q.questionText));
            qHeader.add(qTextLabel, BorderLayout.CENTER);

            JToggleButton bookmarkButton = new JToggleButton("Bookmark");
            bookmarkButton.setFocusPainted(false);
            bookmarkButton.addActionListener(e -> {
                bookmarks.put(q.questionId, bookmarkButton.isSelected());
            });
            qHeader.add(bookmarkButton, BorderLayout.EAST);
            qPanel.add(qHeader, BorderLayout.NORTH);

            // Options
            JPanel optionsPanel = new JPanel(new GridLayout(q.options.length, 1, 0, 5));
            ButtonGroup group = new ButtonGroup();

            for (int oIndex = 0; oIndex < q.options.length; oIndex++) {
                final int optionIndex = oIndex;
                JRadioButton optionRadio = new JRadioButton(q.options[oIndex]);
                optionRadio.setBackground(new Color(243, 244, 246));
                optionRadio.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 5));

                optionRadio.addActionListener(e -> {
                    answers.put(q.questionId, optionIndex);
                });
                group.add(optionRadio);
                optionsPanel.add(optionRadio);
            }
            qPanel.add(optionsPanel, BorderLayout.CENTER);

            questionsContainer.add(qPanel);
            questionsContainer.add(Box.createVerticalStrut(10));
        }

        JScrollPane qScrollPane = new JScrollPane(questionsContainer);
        qScrollPane.setBorder(null);
        takerPanel.add(qScrollPane, BorderLayout.CENTER);

        // Submission Button
        JButton submitButton = new JButton("Final Submit");
        submitButton.setBackground(new Color(16, 185, 129));
        submitButton.setForeground(Color.WHITE);
        submitButton.setFont(new Font("SansSerif", Font.BOLD, 18));
        submitButton.setPreferredSize(new Dimension(300, 50));
        submitButton.setFocusPainted(false);
        submitButton.addActionListener(e -> {
            timer.stop();
            if (JOptionPane.showConfirmDialog(this, "Are you sure you want to submit the test?", "Confirm Submission", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
                handleSubmitTest(answers, shuffledQuestions, false);
            } else {
                timer.start();
            }
        });

        JPanel bottomPanel = new JPanel(new FlowLayout(FlowLayout.CENTER));
        bottomPanel.setBorder(BorderFactory.createEmptyBorder(10, 0, 10, 0));
        bottomPanel.add(submitButton);
        takerPanel.add(bottomPanel, BorderLayout.SOUTH);

        return takerPanel;
    }

    // Submission Logic
    private void handleSubmitTest(Map<String, Integer> submittedAnswers, List<Question> shuffledQuestions, boolean isAuto) {
        int score = 0;
        int totalQuestions = activeTest.questionList.size();

        // Find the original test structure (in case questions were shuffled/modified)
        Test originalTest = testRepo.stream().filter(t -> t.testId.equals(activeTest.testId)).findFirst().orElse(null);

        if (originalTest != null) {
            for (Question q : originalTest.questionList) {
                if (submittedAnswers.containsKey(q.questionId) && submittedAnswers.get(q.questionId) == q.correctOptionIndex) {
                    score++;
                }
            }
        }

        // Create Result Object
        Result result = new Result(
                UUID.randomUUID().toString(),
                activeTest.testId,
                activeTest.testTitle,
                currentUserId,
                score,
                totalQuestions,
                submittedAnswers
        );

        saveResultToDB(result);

        String message = isAuto
                ? "Time is up. Test auto-submitted. Score: " + score + "/" + totalQuestions
                : "Test submitted successfully! Score: " + score + "/" + totalQuestions;

        JOptionPane.showMessageDialog(this, message, "Test Complete", JOptionPane.INFORMATION_MESSAGE);

        // Cleanup and navigate
        activeTest = null;
        setView("dashboard");
    }

    // Results Viewer Screen
    private JPanel createResultsViewer(boolean isStudentView) {
        JPanel viewerPanel = new JPanel(new BorderLayout(10, 10));
        viewerPanel.setBorder(BorderFactory.createEmptyBorder(30, 30, 30, 30));
        viewerPanel.setBackground(new Color(249, 250, 251));

        JLabel titleLabel = new JLabel(isStudentView ? "My Scores (Results)" : "All Test Reports");
        titleLabel.setFont(new Font("SansSerif", Font.BOLD, 28));
        titleLabel.setForeground(new Color(79, 70, 229));
        viewerPanel.add(titleLabel, BorderLayout.NORTH);

        // Filter results
        List<Result> filteredResults = resultRepo.stream()
                .filter(r -> !isStudentView || r.studentId.equals(currentUserId))
                .collect(Collectors.toList());

        // Table Model and JTable
        String[] columnNames = isStudentView
                ? new String[]{"Test Title", "Score", "Submitted On", "Action"}
                : new String[]{"Test Title", "Student ID", "Score", "Submitted On", "Action"};

        Object[][] rowData = new Object[filteredResults.size()][columnNames.length];
        for (int i = 0; i < filteredResults.size(); i++) {
            Result r = filteredResults.get(i);
            int col = 0;
            rowData[i][col++] = r.testTitle;
            if (!isStudentView) {
                rowData[i][col++] = r.studentId.substring(0, 8) + "...";
            }
            rowData[i][col++] = r.score + " / " + r.totalQuestions;
            rowData[i][col++] = r.submissionTime.substring(0, 10);
            rowData[i][col] = "Review";
        }

        JTable table = new JTable(rowData, columnNames);
        table.setFillsViewportHeight(true);
        table.setRowHeight(30);

        table.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent e) {
                int column = table.columnAtPoint(e.getPoint());
                int row = table.rowAtPoint(e.getPoint());

                if (column == table.getColumnCount() - 1 && table.getValueAt(row, column).equals("Review")) {
                    Result selectedResult = filteredResults.get(row);
                    showResultDetailModal(selectedResult, isStudentView);
                }
            }
        });

        JScrollPane scrollPane = new JScrollPane(table);
        viewerPanel.add(scrollPane, BorderLayout.CENTER);

        return viewerPanel;
    }

    // Modal Dialog for Review
    private void showResultDetailModal(Result result, boolean isStudentView) {
        JDialog dialog = new JDialog(this, result.testTitle + " - Review", true);
        dialog.setSize(800, 600);
        dialog.setLocationRelativeTo(this);
        dialog.setLayout(new BorderLayout());

        Test originalTest = testRepo.stream().filter(t -> t.testId.equals(result.testId)).findFirst().orElse(null);
        if (originalTest == null) {
            dialog.add(new JLabel("Test data not found."), BorderLayout.CENTER);
            dialog.setVisible(true);
            return;
        }

        // Header
        JPanel header = new JPanel(new FlowLayout(FlowLayout.LEFT));
        header.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        header.add(new JLabel("<html><h1>Score: <span style='color:green;'>" + result.score + " / " + result.totalQuestions + "</span></h1></html>"));
        dialog.add(header, BorderLayout.NORTH);

        // Question Details
        JPanel detailPanel = new JPanel();
        detailPanel.setLayout(new BoxLayout(detailPanel, BoxLayout.Y_AXIS));

        for (int i = 0; i < originalTest.questionList.size(); i++) {
            Question q = originalTest.questionList.get(i);
            Integer submittedIndex = result.submittedAnswers.get(q.questionId);
            int correctIndex = q.correctOptionIndex;
            boolean isCorrect = submittedIndex != null && submittedIndex == correctIndex;

            JPanel qPanel = new JPanel();
            qPanel.setLayout(new BoxLayout(qPanel, BoxLayout.Y_AXIS));
            qPanel.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 5, 0, 0, isCorrect ? new Color(22, 163, 74) : new Color(239, 68, 68)),
                    BorderFactory.createEmptyBorder(10, 10, 10, 10)
            ));
            qPanel.setBackground(isCorrect ? new Color(240, 255, 240) : new Color(255, 240, 240));

            qPanel.add(new JLabel("<html><b>" + (i + 1) + ". " + q.questionText + "</b></html>"));

            for (int oIndex = 0; oIndex < q.options.length; oIndex++) {
                String optionText = q.options[oIndex];
                String style = "";

                if (oIndex == correctIndex) {
                    style = "style='color:green; font-weight:bold;'";
                    optionText = "✓ (Correct) " + optionText;
                }
                if (submittedIndex != null && oIndex == submittedIndex && oIndex != correctIndex) {
                    style = "style='color:red; text-decoration:line-through;'";
                    optionText = "✗ (Your Answer) " + optionText;
                } else if (submittedIndex != null && oIndex == submittedIndex) {
                    optionText = "Your Answer: " + optionText;
                }

                qPanel.add(new JLabel("<html><p " + style + ">" + optionText + "</p></html>"));
            }

            detailPanel.add(qPanel);
            detailPanel.add(Box.createVerticalStrut(10));
        }

        JScrollPane scrollPane = new JScrollPane(detailPanel);
        dialog.add(scrollPane, BorderLayout.CENTER);

        JButton closeButton = new JButton("Close");
        closeButton.addActionListener(e -> dialog.dispose());
        JPanel footer = new JPanel();
        footer.add(closeButton);
        dialog.add(footer, BorderLayout.SOUTH);

        dialog.setVisible(true);
    }

    // --- MAIN METHOD ---
    public static void main(String[] args) {
        SwingUtilities.invokeLater(OnlineExamSystem::new);
    }
}