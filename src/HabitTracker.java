
import javax.swing.*;
import javax.swing.table.AbstractTableModel;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.List;

public class HabitTracker extends JFrame {

    private final List<Habit> habits = new ArrayList<>();

    private HabitTableModel tableModel;
    private JTable habitTable;

    private JLabel totalHabitsLabel;
    private JLabel completedLabel;
    private JLabel consistencyLabel;

    private ToastManager toastManager;

    private static final String FILE_NAME = "habits.txt";

    public HabitTracker() {

        setTitle("Daily Habit Tracker");
        setSize(850, 550);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        loadHabits();

        createUI();

        toastManager = new ToastManager(this);

        updateStatistics();

        setVisible(true);

        showToast("Welcome to Habit Tracker!", "INFO");
    }

    // ================= UI =================

    private void createUI() {

        JPanel mainPanel = new JPanel(new BorderLayout(15, 15));
        mainPanel.setBackground(new Color(242, 245, 250));
        mainPanel.setBorder(new EmptyBorder(20, 25, 20, 25));

        // Header
        JLabel heading = new JLabel("DAILY HABIT TRACKER");

        heading.setFont(new Font("Arial", Font.BOLD, 25));
        heading.setForeground(new Color(40, 60, 100));

        mainPanel.add(heading, BorderLayout.NORTH);

        // Center panel
        JPanel centerPanel = new JPanel(new BorderLayout(10, 15));
        centerPanel.setOpaque(false);

        // Statistics
        JPanel statsPanel = new JPanel(new GridLayout(1, 3, 15, 15));

        totalHabitsLabel = createStatLabel("Total Habits: 0");
        completedLabel = createStatLabel("Completed Today: 0");
        consistencyLabel = createStatLabel("Consistency: 0%");

        statsPanel.add(totalHabitsLabel);
        statsPanel.add(completedLabel);
        statsPanel.add(consistencyLabel);

        centerPanel.add(statsPanel, BorderLayout.NORTH);

        // Table
        tableModel = new HabitTableModel();
        habitTable = new JTable(tableModel);

        habitTable.setRowHeight(38);
        habitTable.setFont(new Font("Arial", Font.PLAIN, 14));
        habitTable.getTableHeader().setFont(
                new Font("Arial", Font.BOLD, 14)
        );

        habitTable.getTableHeader().setReorderingAllowed(false);

        JScrollPane scrollPane = new JScrollPane(habitTable);

        centerPanel.add(scrollPane, BorderLayout.CENTER);

        // Buttons
        JPanel buttonPanel = new JPanel(
                new FlowLayout(FlowLayout.CENTER, 12, 5)
        );

        buttonPanel.setOpaque(false);

        JButton addButton = new JButton("Add Habit");
        JButton editButton = new JButton("Edit Habit");
        JButton deleteButton = new JButton("Delete Habit");
        JButton historyButton = new JButton("View History");

        buttonPanel.add(addButton);
        buttonPanel.add(editButton);
        buttonPanel.add(deleteButton);
        buttonPanel.add(historyButton);

        centerPanel.add(buttonPanel, BorderLayout.SOUTH);

        mainPanel.add(centerPanel, BorderLayout.CENTER);

        add(mainPanel);

        // Button events
        addButton.addActionListener(e -> addHabit());
        editButton.addActionListener(e -> editHabit());
        deleteButton.addActionListener(e -> deleteHabit());
        historyButton.addActionListener(e -> showHistory());

        // Toggle today's completion by double-clicking
        habitTable.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {

                if (e.getClickCount() == 2) {
                    int row = habitTable.rowAtPoint(e.getPoint());
                    int column = habitTable.columnAtPoint(e.getPoint());

                    if (row >= 0 && column == 1) {
                        toggleHabit(row);
                    }
                }
            }
        });
    }

    private JLabel createStatLabel(String text) {

        JLabel label = new JLabel(text, SwingConstants.CENTER);

        label.setFont(new Font("Arial", Font.BOLD, 16));
        label.setOpaque(true);
        label.setBackground(Color.WHITE);
        label.setBorder(
                BorderFactory.createEmptyBorder(15, 5, 15, 5)
        );

        return label;
    }

    // ================= HABIT OPERATIONS =================

    private void addHabit() {

        String name = JOptionPane.showInputDialog(
                this,
                "Enter your new habit:",
                "Add Habit",
                JOptionPane.PLAIN_MESSAGE
        );

        if (name == null) {
            return;
        }

        name = name.trim();

        if (name.isEmpty()) {
            showToast("Habit name cannot be empty!", "WARNING");
            return;
        }

        for (Habit habit : habits) {
            if (habit.name.equalsIgnoreCase(name)) {
                showToast("Habit already exists!", "ERROR");
                return;
            }
        }

        habits.add(new Habit(name, LocalDate.now()));

        saveHabits();
        refreshTable();
        updateStatistics();

        showToast("Habit added successfully!", "SUCCESS");
    }

    private void editHabit() {

        int row = getSelectedRow();

        if (row == -1) {
            showToast("Please select a habit first!", "WARNING");
            return;
        }

        Habit habit = habits.get(row);

        String newName = JOptionPane.showInputDialog(
                this,
                "Update habit name:",
                habit.name
        );

        if (newName == null) {
            return;
        }

        newName = newName.trim();

        if (newName.isEmpty()) {
            showToast("Habit name cannot be empty!", "WARNING");
            return;
        }

        for (Habit existing : habits) {
            if (existing != habit &&
                    existing.name.equalsIgnoreCase(newName)) {

                showToast("Habit already exists!", "ERROR");
                return;
            }
        }

        habit.name = newName;

        saveHabits();
        refreshTable();

        showToast("Habit updated successfully!", "SUCCESS");
    }

    private void deleteHabit() {

        int row = getSelectedRow();

        if (row == -1) {
            showToast("Please select a habit first!", "WARNING");
            return;
        }

        int choice = JOptionPane.showConfirmDialog(
                this,
                "Are you sure you want to delete this habit?",
                "Confirm Delete",
                JOptionPane.YES_NO_OPTION
        );

        if (choice == JOptionPane.YES_OPTION) {

            habits.remove(row);

            saveHabits();
            refreshTable();
            updateStatistics();

            showToast("Habit deleted successfully!", "SUCCESS");
        }
    }

    private int getSelectedRow() {
        int row = habitTable.getSelectedRow();

        if (row == -1) {
            return -1;
        }

        return habitTable.convertRowIndexToModel(row);
    }

    // ================= COMPLETION =================

    private void toggleHabit(int row) {

        if (row < 0 || row >= habits.size()) {
            return;
        }

        Habit habit = habits.get(row);

        LocalDate today = LocalDate.now();

        if (habit.completedDates.contains(today)) {

            habit.completedDates.remove(today);

            showToast("Habit marked incomplete!", "WARNING");

        } else {

            habit.completedDates.add(today);

            showToast("Great job! Habit completed!", "SUCCESS");
        }

        saveHabits();
        refreshTable();
        updateStatistics();
    }

    // ================= STREAK =================

    private int calculateStreak(Habit habit) {

        LocalDate date = LocalDate.now();

        // If today is not complete, check yesterday
        if (!habit.completedDates.contains(date)) {
            date = date.minusDays(1);
        }

        int streak = 0;

        while (!date.isBefore(habit.createdDate)) {

            if (habit.completedDates.contains(date)) {
                streak++;
                date = date.minusDays(1);
            } else {
                break;
            }
        }

        return streak;
    }

    // ================= CONSISTENCY =================

    private double calculateConsistency(Habit habit) {

        LocalDate today = LocalDate.now();

        long totalDays = ChronoUnit.DAYS.between(
                habit.createdDate,
                today
        ) + 1;

        long completedDays = habit.completedDates.stream()
                .filter(date ->
                        !date.isBefore(habit.createdDate) &&
                                !date.isAfter(today)
                )
                .count();

        return (completedDays * 100.0) / totalDays;
    }

    // ================= STATISTICS =================

    private void updateStatistics() {

        int total = habits.size();
        int completed = 0;

        double totalConsistency = 0;

        for (Habit habit : habits) {

            if (habit.completedDates.contains(LocalDate.now())) {
                completed++;
            }

            totalConsistency += calculateConsistency(habit);
        }

        double averageConsistency =
                total == 0 ? 0 : totalConsistency / total;

        totalHabitsLabel.setText("Total Habits: " + total);

        completedLabel.setText(
                "Completed Today: " + completed + "/" + total
        );

        consistencyLabel.setText(
                String.format("Consistency: %.1f%%", averageConsistency)
        );
    }

    // ================= HISTORY =================

    private void showHistory() {

        int row = getSelectedRow();

        if (row == -1) {
            showToast("Select a habit to view its history!", "WARNING");
            return;
        }

        Habit habit = habits.get(row);

        StringBuilder history = new StringBuilder();

        history.append("Habit: ")
                .append(habit.name)
                .append("\n\nLast 7 Days:\n\n");

        for (int i = 6; i >= 0; i--) {

            LocalDate date = LocalDate.now().minusDays(i);

            boolean completed =
                    habit.completedDates.contains(date);

            history.append(date)
                    .append("   ")
                    .append(completed ? "[COMPLETED]" : "[MISSED]")
                    .append("\n");
        }

        history.append("\nCurrent Streak: ")
                .append(calculateStreak(habit))
                .append(" days");

        history.append("\nConsistency: ")
                .append(String.format(
                        "%.1f%%",
                        calculateConsistency(habit)
                ));

        JTextArea area = new JTextArea(history.toString());

        area.setEditable(false);
        area.setFont(new Font("Monospaced", Font.PLAIN, 14));
        area.setBorder(new EmptyBorder(10, 10, 10, 10));

        JOptionPane.showMessageDialog(
                this,
                new JScrollPane(area),
                "Habit History",
                JOptionPane.INFORMATION_MESSAGE
        );
    }

    // ================= TABLE =================

    private void refreshTable() {

        tableModel.fireTableDataChanged();
    }

    private class HabitTableModel extends AbstractTableModel {

        private final String[] columns = {
                "Habit",
                "Today",
                "Streak",
                "Consistency"
        };

        @Override
        public int getRowCount() {
            return habits.size();
        }

        @Override
        public int getColumnCount() {
            return columns.length;
        }

        @Override
        public String getColumnName(int column) {
            return columns[column];
        }

        @Override
        public Object getValueAt(int row, int column) {

            Habit habit = habits.get(row);

            switch (column) {

                case 0:
                    return habit.name;

                case 1:
                    return habit.completedDates.contains(
                            LocalDate.now()
                    ) ? "Completed" : "Pending";

                case 2:
                    return calculateStreak(habit) + " days";

                case 3:
                    return String.format(
                            "%.1f%%",
                            calculateConsistency(habit)
                    );

                default:
                    return "";
            }
        }
    }

    // ================= FILE STORAGE =================

    private void saveHabits() {

        try (BufferedWriter writer = new BufferedWriter(
                new OutputStreamWriter(
                        new FileOutputStream(FILE_NAME),
                        StandardCharsets.UTF_8
                )
        )) {

            for (Habit habit : habits) {

                String encodedName = Base64.getEncoder()
                        .encodeToString(
                                habit.name.getBytes(StandardCharsets.UTF_8)
                        );

                StringBuilder dates = new StringBuilder();

                for (LocalDate date : habit.completedDates) {

                    if (dates.length() > 0) {
                        dates.append(",");
                    }

                    dates.append(date);
                }

                writer.write(
                        encodedName + "|" +
                                habit.createdDate + "|" +
                                dates
                );

                writer.newLine();
            }

        } catch (IOException e) {

            showToast("Unable to save habits!", "ERROR");
        }
    }

    private void loadHabits() {

        File file = new File(FILE_NAME);

        if (!file.exists()) {
            return;
        }

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(
                        new FileInputStream(file),
                        StandardCharsets.UTF_8
                )
        )) {

            String line;

            while ((line = reader.readLine()) != null) {

                try {

                    String[] parts = line.split("\\|", -1);

                    if (parts.length != 3) {
                        continue;
                    }

                    String name = new String(
                            Base64.getDecoder().decode(parts[0]),
                            StandardCharsets.UTF_8
                    );

                    LocalDate createdDate =
                            LocalDate.parse(parts[1]);

                    Habit habit = new Habit(name, createdDate);

                    if (!parts[2].isEmpty()) {

                        String[] dates = parts[2].split(",");

                        for (String date : dates) {
                            habit.completedDates.add(
                                    LocalDate.parse(date)
                            );
                        }
                    }

                    habits.add(habit);

                } catch (IllegalArgumentException e) {

                    System.out.println("Skipping invalid habit record.");
                }
            }

        } catch (IOException e) {

            System.out.println("Unable to load habit data.");
        }
    }

    // ================= TOAST NOTIFICATIONS =================

    private void showToast(String message, String type) {

        if (toastManager != null) {
            toastManager.show(message, type);
        }
    }

    private static class ToastManager {

        private final JFrame owner;

        private JWindow toastWindow;
        private javax.swing.Timer dismissTimer;

        ToastManager(JFrame owner) {
            this.owner = owner;
        }

        void show(String message, String type) {

            if (toastWindow != null) {
                toastWindow.dispose();
            }

            if (dismissTimer != null) {
                dismissTimer.stop();
            }

            Color color;

            switch (type) {

                case "SUCCESS":
                    color = new Color(46, 139, 87);
                    break;

                case "ERROR":
                    color = new Color(210, 65, 65);
                    break;

                case "WARNING":
                    color = new Color(220, 155, 35);
                    break;

                default:
                    color = new Color(55, 120, 220);
            }

            toastWindow = new JWindow(owner);

            JPanel panel = new JPanel(new BorderLayout());

            panel.setBackground(color);
            panel.setBorder(
                    BorderFactory.createCompoundBorder(
                            BorderFactory.createLineBorder(
                                    color.darker(),
                                    1
                            ),
                            new EmptyBorder(14, 20, 14, 20)
                    )
            );

            JLabel label = new JLabel(message);

            label.setForeground(Color.WHITE);
            label.setFont(new Font("Arial", Font.BOLD, 14));

            panel.add(label, BorderLayout.CENTER);

            toastWindow.add(panel);

            toastWindow.pack();

            Point location = owner.getLocationOnScreen();

            int x = location.x + owner.getWidth()
                    - toastWindow.getWidth() - 25;

            int y = location.y + 65;

            toastWindow.setLocation(x, y);

            toastWindow.setAlwaysOnTop(true);
            toastWindow.setVisible(true);

            // Automatically dismiss after 2.5 seconds
            dismissTimer = new javax.swing.Timer(2500, e -> {
                toastWindow.dispose();
                toastWindow = null;
            });

            dismissTimer.setRepeats(false);
            dismissTimer.start();
        }

        void close() {

            if (dismissTimer != null) {
                dismissTimer.stop();
            }

            if (toastWindow != null) {
                toastWindow.dispose();
                toastWindow = null;
            }
        }
    }

    // ================= HABIT MODEL =================

    private static class Habit {

        String name;

        LocalDate createdDate;

        Set<LocalDate> completedDates = new TreeSet<>();

        Habit(String name, LocalDate createdDate) {

            this.name = name;
            this.createdDate = createdDate;
        }
    }

    // ================= MAIN =================

    public static void main(String[] args) {

        SwingUtilities.invokeLater(() -> {
            new HabitTracker();
        });
    }
}
