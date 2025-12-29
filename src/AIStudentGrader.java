import org.json.JSONObject;

import javax.swing.*;
import java.awt.*;
import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

public class AIStudentGrader extends JFrame {

    private JTextArea outputArea;
    private JTextField nameField, marksField;
    private JTextArea answerField;
    private JCheckBox strictGradingCheckbox;
    private JCheckBox deductSpellingCheckbox;
    private JCheckBox deductGrammarCheckbox;
    private JCheckBox requireKeywordsCheckbox;
    private JSlider strictnessSlider;

    public AIStudentGrader() {
        setTitle("AI Student Answer Sheet Analyzer - Strict Mode");
        setSize(900, 800);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        JPanel mainPanel = new JPanel(new BorderLayout(10, 10));
        mainPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        // Input Panel
        JPanel inputPanel = new JPanel(new GridBagLayout());
        inputPanel.setBorder(BorderFactory.createTitledBorder("Student Information"));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(5, 5, 5, 5);

        // Student Name
        gbc.gridx = 0; gbc.gridy = 0;
        inputPanel.add(new JLabel("Student Name:"), gbc);
        gbc.gridx = 1; gbc.gridy = 0;
        gbc.weightx = 1.0;
        nameField = new JTextField();
        inputPanel.add(nameField, gbc);

        // Total Marks
        gbc.gridx = 0; gbc.gridy = 1;
        gbc.weightx = 0;
        inputPanel.add(new JLabel("Total Marks:"), gbc);
        gbc.gridx = 1; gbc.gridy = 1;
        gbc.weightx = 1.0;
        marksField = new JTextField();
        inputPanel.add(marksField, gbc);

        // Answer Area
        gbc.gridx = 0; gbc.gridy = 2;
        gbc.weightx = 0;
        inputPanel.add(new JLabel("Paste Student Answers Here:"), gbc);
        gbc.gridx = 0; gbc.gridy = 3;
        gbc.gridwidth = 2;
        gbc.fill = GridBagConstraints.BOTH;
        gbc.weightx = 1.0;
        gbc.weighty = 1.0;
        answerField = new JTextArea(8, 40);
        answerField.setLineWrap(true);
        answerField.setWrapStyleWord(true);
        JScrollPane answerScroll = new JScrollPane(answerField);
        answerScroll.setPreferredSize(new Dimension(400, 150));
        inputPanel.add(answerScroll, gbc);

        mainPanel.add(inputPanel, BorderLayout.NORTH);

        // Options Panel
        JPanel optionsPanel = new JPanel(new GridLayout(2, 1, 10, 10));
        optionsPanel.setBorder(BorderFactory.createTitledBorder("Grading Options"));

        // Checkboxes Panel
        JPanel checkboxesPanel = new JPanel(new GridLayout(2, 2, 10, 5));
        strictGradingCheckbox = new JCheckBox("Enable Strict Grading", true);
        deductSpellingCheckbox = new JCheckBox("Deduct Spelling Errors");
        deductGrammarCheckbox = new JCheckBox("Deduct Grammar Errors");
        requireKeywordsCheckbox = new JCheckBox("Require Keywords");

        checkboxesPanel.add(strictGradingCheckbox);
        checkboxesPanel.add(deductSpellingCheckbox);
        checkboxesPanel.add(deductGrammarCheckbox);
        checkboxesPanel.add(requireKeywordsCheckbox);

        // Slider Panel
        JPanel sliderPanel = new JPanel(new BorderLayout(10, 5));
        sliderPanel.add(new JLabel("Grading Strictness Level:"), BorderLayout.WEST);
        strictnessSlider = new JSlider(1, 10, 7);
        strictnessSlider.setMajorTickSpacing(1);
        strictnessSlider.setMinorTickSpacing(1);
        strictnessSlider.setPaintTicks(true);
        strictnessSlider.setPaintLabels(true);
        strictnessSlider.setSnapToTicks(true);
        sliderPanel.add(strictnessSlider, BorderLayout.CENTER);

        optionsPanel.add(checkboxesPanel);
        optionsPanel.add(sliderPanel);

        // Button Panel
        JPanel buttonPanel = new JPanel();
        JButton analyzeBtn = new JButton("Analyze Answers Strictly");
        analyzeBtn.setFont(new Font("Arial", Font.BOLD, 14));
        analyzeBtn.setBackground(new Color(70, 130, 180));
        analyzeBtn.setForeground(Color.WHITE);
        buttonPanel.add(analyzeBtn);

        // Center Panel for options and button
        JPanel centerPanel = new JPanel(new BorderLayout(10, 10));
        centerPanel.add(optionsPanel, BorderLayout.CENTER);
        centerPanel.add(buttonPanel, BorderLayout.SOUTH);

        mainPanel.add(centerPanel, BorderLayout.CENTER);

        // Output Area
        JPanel outputPanel = new JPanel(new BorderLayout());
        outputPanel.setBorder(BorderFactory.createTitledBorder("Analysis Results"));
        outputArea = new JTextArea();
        outputArea.setFont(new Font("Consolas", Font.PLAIN, 12));
        outputArea.setEditable(false);
        outputArea.setBackground(new Color(248, 248, 248));
        JScrollPane outputScroll = new JScrollPane(outputArea);
        outputScroll.setPreferredSize(new Dimension(400, 250));
        outputPanel.add(outputScroll, BorderLayout.CENTER);

        mainPanel.add(outputPanel, BorderLayout.SOUTH);

        add(mainPanel);

        // Button action with improved error handling
        analyzeBtn.addActionListener(e -> analyzeAnswers());
    }

    private void analyzeAnswers() {
        try {
            String studentName = nameField.getText().trim();
            String marksText = marksField.getText().trim();
            String studentAnswers = answerField.getText().trim();

            // Validation
            if (studentName.isEmpty()) {
                outputArea.setText("Error: Please enter student name.");
                return;
            }

            if (marksText.isEmpty()) {
                outputArea.setText("Error: Please enter total marks.");
                return;
            }

            if (studentAnswers.isEmpty()) {
                outputArea.setText("Error: Please provide the student's answers.");
                return;
            }

            int totalMarks;
            try {
                totalMarks = Integer.parseInt(marksText);
                if (totalMarks <= 0) {
                    outputArea.setText("Error: Total marks must be greater than 0.");
                    return;
                }
            } catch (NumberFormatException e) {
                outputArea.setText("Error: Total marks must be a valid number.");
                return;
            }

            int strictnessLevel = strictnessSlider.getValue();

            outputArea.setText("Analyzing with AI (Strict Mode)...\nPlease wait...\n\n");

            // Run API call in background thread to prevent UI freezing
            SwingWorker<String, Void> worker = new SwingWorker<>() {
                @Override
                protected String doInBackground() {
                    return OpenRouterClient.analyzeStudentCopy(
                            studentName,
                            studentAnswers,
                            totalMarks,
                            strictGradingCheckbox.isSelected(),
                            deductSpellingCheckbox.isSelected(),
                            deductGrammarCheckbox.isSelected(),
                            requireKeywordsCheckbox.isSelected(),
                            strictnessLevel
                    );
                }

                @Override
                protected void done() {
                    try {
                        String result = get();
                        outputArea.setText(result);
                    } catch (Exception ex) {
                        outputArea.setText("Error during analysis: " + ex.getMessage() +
                                "\n\nPlease check your internet connection and API key.");
                    }
                }
            };
            worker.execute();

        } catch (Exception ex) {
            outputArea.setText("Unexpected error: " + ex.getMessage());
        }
    }

    public static class OpenRouterClient {
        private static final String API_URL = "https://openrouter.ai/api/v1/chat/completions";
        private static final String API_KEY = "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";

        public static String analyzeStudentCopy(String studentName, String extractedText, int totalMarks,
                                                boolean strictGrading, boolean deductSpelling,
                                                boolean deductGrammar, boolean requireKeywords,
                                                int strictnessLevel) {
            try {
                // Create HTTP client with longer timeout
                HttpClient client = HttpClient.newBuilder()
                        .connectTimeout(Duration.ofSeconds(45))
                        .build();

                // Build strict grading instructions
                StringBuilder gradingInstructions = new StringBuilder();
                gradingInstructions.append("ANALYZE THIS STUDENT'S ANSWER SHEET WITH STRICT GRADING CRITERIA.\n\n");

                if (strictGrading) {
                    gradingInstructions.append("STRICT GRADING MODE ENABLED - APPLY RIGOROUS EVALUATION:\n");
                    gradingInstructions.append("- Mark answers strictly against ideal model answers\n");
                    gradingInstructions.append("- Partial marks only for partially correct answers\n");
                    gradingInstructions.append("- No marks for irrelevant or incorrect information\n");
                }

                if (deductSpelling) {
                    gradingInstructions.append("- DEDUCT 0.5 MARKS FOR EACH SPELLING ERROR\n");
                }

                if (deductGrammar) {
                    gradingInstructions.append("- DEDUCT 0.5 MARKS FOR EACH GRAMMAR ERROR\n");
                }

                if (requireKeywords) {
                    gradingInstructions.append("- REQUIRE KEY CONCEPT KEYWORDS FOR FULL MARKS\n");
                    gradingInstructions.append("- Missing keywords will result in mark deductions\n");
                }

                gradingInstructions.append("- Strictness Level: ").append(strictnessLevel).append("/10\n\n");

                gradingInstructions.append("GRADING RUBRIC:\n");
                gradingInstructions.append("A+ (95-100%): Exceptional understanding, no errors, exceeds expectations\n");
                gradingInstructions.append("A (85-94%): Excellent understanding, minor errors only\n");
                gradingInstructions.append("B (75-84%): Good understanding with some conceptual errors\n");
                gradingInstructions.append("C (65-74%): Average understanding with significant errors\n");
                gradingInstructions.append("D (55-64%): Below average, major conceptual gaps\n");
                gradingInstructions.append("F (0-54%): Poor understanding, failed to demonstrate knowledge\n\n");

                // Prepare the request content with better formatting
                String prompt = String.format(
                        "%s" +
                                "STUDENT DETAILS:\n" +
                                "Student: %s\n" +
                                "Total Marks: %d\n\n" +
                                "STUDENT'S ANSWERS:\n%s\n\n" +
                                "YOUR TASK:\n" +
                                "1. Evaluate each answer STRICTLY against ideal model answers\n" +
                                "2. Identify and count spelling/grammar errors if applicable\n" +
                                "3. Check for required keywords and concepts\n" +
                                "4. Calculate marks OBTAINED (be strict in allocation)\n" +
                                "5. Calculate percentage based on strict evaluation\n" +
                                "6. Assign grade based on strict rubric above\n" +
                                "7. Provide DETAILED feedback highlighting:\n" +
                                "   - Specific errors and misconceptions\n" +
                                "   - Missing key concepts\n" +
                                "   - Areas needing improvement\n" +
                                "   - Spelling/grammar issues if applicable\n" +
                                "8. Be brutally honest - do not inflate marks\n\n" +
                                "FORMAT YOUR RESPONSE AS:\n" +
                                "=== STRICT EVALUATION RESULTS ===\n" +
                                "Student: [Name]\n" +
                                "Total Marks: [X]\n" +
                                "Marks Obtained: [Y] (Be strict!)\n" +
                                "Percentage: [Z]%%\n" +
                                "Grade: [Grade]\n" +
                                "=== DETAILED ANALYSIS ===\n" +
                                "[Question-by-question breakdown with strict evaluation]\n" +
                                "=== ERRORS IDENTIFIED ===\n" +
                                "[List all errors, misconceptions, and issues found]\n" +
                                "=== TEACHER FEEDBACK ===\n" +
                                "[Constructive but strict feedback for improvement]",
                        gradingInstructions.toString(),
                        studentName,
                        totalMarks,
                        extractedText
                );

                // Build JSON request properly
                JSONObject message = new JSONObject();
                message.put("role", "user");
                message.put("content", prompt);

                JSONObject requestBodyJson = new JSONObject();
                requestBodyJson.put("model", "openai/gpt-4o-mini");
                requestBodyJson.put("messages", new org.json.JSONArray().put(message));
                requestBodyJson.put("temperature", 0.1); // Lower temperature for more consistent results

                String requestBody = requestBodyJson.toString();

                // Create HTTP request
                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(API_URL))
                        .header("Authorization", "Bearer " + API_KEY)
                        .header("Content-Type", "application/json")
                        .header("Accept", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                        .timeout(Duration.ofSeconds(60))
                        .build();

                // Send request and get response
                HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

                if (response.statusCode() != HttpURLConnection.HTTP_OK) {
                    return String.format("API Error: Request failed with status code %d%nResponse: %s",
                            response.statusCode(), response.body());
                }

                // Parse JSON response
                JSONObject jsonResponse = new JSONObject(response.body());
                return jsonResponse.getJSONArray("choices")
                        .getJSONObject(0)
                        .getJSONObject("message")
                        .getString("content");

            } catch (IOException e) {
                return "Network error: Please check your internet connection. Details: " + e.getMessage();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return "Request was interrupted. Please try again.";
            } catch (Exception e) {
                return "Analysis error: " + e.getMessage() +
                        "\n\nPlease ensure:\n" +
                        "1. Your API key is valid\n" +
                        "2. You have internet connectivity\n" +
                        "3. The OpenRouter service is available";
            }
        }
    }

    public static void main(String[] args) {
        // Set system look and feel for better appearance
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
            e.printStackTrace();
        }

        SwingUtilities.invokeLater(() -> {
            AIStudentGrader grader = new AIStudentGrader();
            grader.setVisible(true);
        });
    }
}