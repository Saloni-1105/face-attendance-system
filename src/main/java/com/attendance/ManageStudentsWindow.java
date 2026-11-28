package com.attendance;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

/** Window where a teacher can add new students and remove old ones with one click. */
public class ManageStudentsWindow extends JFrame {

    // If fewer photos than this were captured, the registration is cancelled
    private static final int MIN_PHOTOS = 20;

    private final StudentDAO dao = new StudentDAO();
    private final List<Integer> ids = new ArrayList<>();   // student id for each table row

    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"Roll No", "Name", "Parent Email"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(model);
    private final JButton addButton = new JButton("Add student");
    private final JButton removeButton = new JButton("Remove selected student");
    private final JLabel statusLabel = new JLabel(" ");

    public ManageStudentsWindow() {
        setTitle("Manage Students");
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setSize(760, 520);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(0, 12));

        // Header
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(new Color(30, 41, 59));
        header.setBorder(BorderFactory.createEmptyBorder(14, 20, 14, 20));
        JLabel title = new JLabel("Manage Students");
        title.setForeground(Color.WHITE);
        title.setFont(new Font("Segoe UI", Font.BOLD, 22));
        header.add(title, BorderLayout.WEST);
        add(header, BorderLayout.NORTH);

        // Table
        table.setRowHeight(28);
        table.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 13));
        JPanel center = new JPanel(new BorderLayout());
        center.setBorder(BorderFactory.createEmptyBorder(0, 20, 0, 20));
        center.add(new JScrollPane(table), BorderLayout.CENTER);
        add(center, BorderLayout.CENTER);

        // Buttons
        addButton.addActionListener(e -> addStudent());
        removeButton.addActionListener(e -> removeStudent());
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        buttons.add(addButton);
        buttons.add(removeButton);

        JPanel footer = new JPanel(new BorderLayout());
        footer.setBorder(BorderFactory.createEmptyBorder(0, 20, 15, 20));
        footer.add(statusLabel, BorderLayout.WEST);
        footer.add(buttons, BorderLayout.EAST);
        add(footer, BorderLayout.SOUTH);

        loadStudents();
    }

    /** Reads all students from MySQL and shows them in the table. */
    private void loadStudents() {
        ids.clear();
        model.setRowCount(0);
        for (String[] row : dao.getAllStudents()) {
            ids.add(Integer.parseInt(row[0]));
            model.addRow(new String[]{row[1], row[2], row[3]});
        }
    }

    private void setBusy(boolean busy, String message) {
        addButton.setEnabled(!busy);
        removeButton.setEnabled(!busy);
        statusLabel.setText(message);
    }

    // ---------------------------------------------------------------- ADD

    private void addStudent() {
        JTextField nameField = new JTextField(20);
        JTextField rollField = new JTextField(20);
        JTextField emailField = new JTextField(20);

        JPanel form = new JPanel(new GridLayout(0, 1, 0, 6));
        form.add(new JLabel("Student name"));
        form.add(nameField);
        form.add(new JLabel("Roll number"));
        form.add(rollField);
        form.add(new JLabel("Parent email (optional)"));
        form.add(emailField);

        int result = JOptionPane.showConfirmDialog(this, form, "Add student",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (result != JOptionPane.OK_OPTION) return;

        String name = nameField.getText().trim();
        String roll = rollField.getText().trim();
        String email = emailField.getText().trim();

        if (name.isEmpty() || roll.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Name and roll number are required.");
            return;
        }
        if (!email.isEmpty() && !email.contains("@")) {
            JOptionPane.showMessageDialog(this, "Parent email does not look correct.");
            return;
        }
        if (dao.rollExists(roll)) {
            JOptionPane.showMessageDialog(this, "A student with roll number " + roll + " already exists.");
            return;
        }

        JOptionPane.showMessageDialog(this,
                "The camera will open now. Look at the camera until 30 photos are captured.");
        setBusy(true, "Capturing photos and training the model...");

        // Run in the background so this window does not freeze
        new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() {
                int id = dao.addStudent(name, roll, email);
                if (id == -1) return "Could not add the student. Check the terminal for the error.";

                try {
                    new FaceRegistration().capture(id);
                } catch (Exception e) {
                    System.out.println("Camera error: " + e.getMessage());
                }

                int photos = countPhotos(id);
                if (photos < MIN_PHOTOS) {
                    // Registration failed or the camera window was closed early: undo everything
                    dao.deleteStudent(id);
                    deleteFolder(new File("faces/" + id));
                    return "Registration cancelled. Only " + photos + " photos were captured.";
                }

                new FaceTrainer().train();
                return name + " was added and the model is trained.";
            }

            @Override
            protected void done() {
                setBusy(false, " ");
                loadStudents();
                try {
                    JOptionPane.showMessageDialog(ManageStudentsWindow.this, get());
                } catch (Exception e) {
                    JOptionPane.showMessageDialog(ManageStudentsWindow.this, "Error: " + e.getMessage());
                }
            }
        }.execute();
    }

    // ------------------------------------------------------------- REMOVE

    private void removeStudent() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Please select a student from the table first.");
            return;
        }

        int id = ids.get(row);
        String name = (String) model.getValueAt(row, 1);

        int answer = JOptionPane.showConfirmDialog(this,
                "Remove " + name + "?\n\nTheir face photos and ALL their attendance records will be deleted.\n"
                        + "This cannot be undone.",
                "Confirm removal", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (answer != JOptionPane.YES_OPTION) return;

        setBusy(true, "Removing student and updating the model...");

        new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() {
                if (!dao.deleteStudent(id)) {
                    return "Could not remove the student. Check the terminal for the error.";
                }
                deleteFolder(new File("faces/" + id));
                new FaceTrainer().train();
                return name + " was removed and the model is updated.";
            }

            @Override
            protected void done() {
                setBusy(false, " ");
                loadStudents();
                try {
                    JOptionPane.showMessageDialog(ManageStudentsWindow.this, get());
                } catch (Exception e) {
                    JOptionPane.showMessageDialog(ManageStudentsWindow.this, "Error: " + e.getMessage());
                }
            }
        }.execute();
    }

    // ------------------------------------------------------------ HELPERS

    private int countPhotos(int studentId) {
        File[] files = new File("faces/" + studentId).listFiles((d, n) -> n.endsWith(".jpg"));
        return files == null ? 0 : files.length;
    }

    /** Deletes a folder and everything inside it. */
    private void deleteFolder(File folder) {
        if (!folder.exists()) return;
        try (Stream<Path> paths = Files.walk(folder.toPath())) {
            paths.sorted(Comparator.reverseOrder()).forEach(p -> p.toFile().delete());
        } catch (IOException e) {
            System.out.println("Could not delete folder " + folder + ": " + e.getMessage());
        }
    }
}