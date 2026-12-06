package gui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import model.ClinicException;
import model.Patient;
import service.ClinicManager;

/**
 * The Patients screen: a form on the left, a search box and table on the right.
 * Every button follows the same pattern: read the input, call the manager,
 * show the result or the error.
 */
public class PatientsPanel extends JPanel {

    private final ClinicManager manager;

    // The form fields
    private final JTextField idField = new JTextField();
    private final JTextField nameField = new JTextField();
    private final JTextField contactField = new JTextField();
    private final JTextField ageField = new JTextField();
    private final JTextField notesField = new JTextField();

    // The search box above the table
    private final JTextField searchField = new JTextField();

    private DefaultTableModel tableModel;
    private JTable table;

    // The ID of the patient currently loaded in the form.
    // null means the form is empty and ready for a NEW patient.
    private String selectedId = null;

    public PatientsPanel(ClinicManager manager) {
        this.manager = manager;

        setLayout(new BorderLayout(0, 20));
        setBackground(mainWindow.PAGE_COLOR);
        setBorder(new EmptyBorder(28, 32, 28, 32));

        add(buildHeader(), BorderLayout.NORTH);

        JPanel body = new JPanel(new BorderLayout(20, 0));
        body.setOpaque(false);
        body.add(buildForm(), BorderLayout.WEST);
        body.add(buildTableSection(), BorderLayout.CENTER);
        add(body, BorderLayout.CENTER);

        refreshTable();
    }

    // -----------------------------------------------------
    //  Building the screen
    // -----------------------------------------------------
    private JPanel buildHeader() {
        JLabel title = new JLabel("Patients");
        title.setFont(mainWindow.TITLE_FONT);
        JLabel note = new JLabel("Register patients and edit their details.");   // CHANGE: subtitle
        note.setFont(mainWindow.NORMAL_FONT);
        note.setForeground(mainWindow.MUTED_TEXT);

        JPanel header = new JPanel(new GridLayout(2, 1));
        header.setOpaque(false);
        header.add(title);
        header.add(note);
        return header;
    }

    private JPanel buildForm() {
        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(mainWindow.BORDER_COLOR),
                new EmptyBorder(18, 18, 18, 18)));
        card.setPreferredSize(new Dimension(300, 0));   // CHANGE: form width

        JLabel heading = new JLabel("Patient details");
        heading.setFont(mainWindow.HEADING_FONT);
        heading.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(heading);
        card.add(Box.createVerticalStrut(14));

        addField(card, "Patient ID", idField);
        addField(card, "Name", nameField);
        addField(card, "Contact number", contactField);
        addField(card, "Age", ageField);
        addField(card, "Notes", notesField);

        JButton addButton = makeButton("Add", mainWindow.SIDEBAR_ACTIVE_COLOR);
        JButton updateButton = makeButton("Update", mainWindow.SIDEBAR_COLOR);
        JButton clearButton = makeButton("Clear", new Color(127, 140, 141));
        addButton.addActionListener(e -> addClicked());
        updateButton.addActionListener(e -> updateClicked());
        clearButton.addActionListener(e -> clearForm());

        JPanel buttons = new JPanel(new GridLayout(1, 3, 8, 0));
        buttons.setOpaque(false);
        buttons.setAlignmentX(Component.LEFT_ALIGNMENT);
        buttons.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        buttons.add(addButton);
        buttons.add(updateButton);
        buttons.add(clearButton);
        card.add(buttons);

        card.add(Box.createVerticalGlue());
        return card;
    }

    // One label + one text box, stacked inside the form
    private void addField(JPanel card, String labelText, JTextField field) {
        JLabel label = new JLabel(labelText);
        label.setFont(mainWindow.NORMAL_FONT);
        label.setForeground(mainWindow.MUTED_TEXT);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);

        field.setFont(mainWindow.NORMAL_FONT);
        field.setAlignmentX(Component.LEFT_ALIGNMENT);
        field.setPreferredSize(new Dimension(100, 32));
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));

        card.add(label);
        card.add(Box.createVerticalStrut(4));
        card.add(field);
        card.add(Box.createVerticalStrut(12));
    }

    private JPanel buildTableSection() {
        JPanel box = new JPanel(new BorderLayout(0, 10));
        box.setOpaque(false);

        // Search row: label + text box. The table updates on every key press.
        JLabel searchLabel = new JLabel("Search by name:");
        searchLabel.setFont(mainWindow.NORMAL_FONT);
        searchField.setFont(mainWindow.NORMAL_FONT);
        searchField.setPreferredSize(new Dimension(100, 32));
        searchField.addKeyListener(new KeyAdapter() {
            @Override
            public void keyReleased(KeyEvent e) {
                refreshTable();
            }
        });
        JPanel searchRow = new JPanel(new BorderLayout(10, 0));
        searchRow.setOpaque(false);
        searchRow.add(searchLabel, BorderLayout.WEST);
        searchRow.add(searchField, BorderLayout.CENTER);
        box.add(searchRow, BorderLayout.NORTH);

        // The table (read-only)
        String[] columns = {"ID", "Name", "Contact", "Age", "Notes"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        table = new JTable(tableModel);
        mainWindow.styleTable(table);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        // When a row is clicked, copy that patient into the form
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                loadSelectedPatient();
            }
        });

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(mainWindow.BORDER_COLOR));
        scroll.getViewport().setBackground(Color.WHITE);
        box.add(scroll, BorderLayout.CENTER);
        return box;
    }

    private JButton makeButton(String text, Color color) {
        JButton b = new JButton(text);
        b.setFont(mainWindow.BOLD_FONT);
        b.setForeground(Color.WHITE);
        b.setBackground(color);
        b.setOpaque(true);
        b.setBorderPainted(false);
        b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    // -----------------------------------------------------
    //  What the buttons do
    // -----------------------------------------------------
    private void addClicked() {
        try {
            if (selectedId != null) {
                throw new ClinicException("A patient is loaded in the form. Click Clear first to add a new one.");
            }
            String id = idField.getText().trim();
            if (id.isEmpty()) {
                throw new ClinicException("Please enter a patient ID.");
            }
            Patient patient = new Patient(id, nameField.getText(),
                    contactField.getText().trim(), readAge(), notesField.getText().trim());
            manager.addPatient(patient);

            refreshTable();
            clearForm();
            JOptionPane.showMessageDialog(this, "Patient added.");
        } catch (ClinicException ex) {
            showError(ex.getMessage());
        }
    }

    private void updateClicked() {
        try {
            if (selectedId == null) {
                throw new ClinicException("Please click a patient in the table first.");
            }
            manager.updatePatient(selectedId, nameField.getText(),
                    contactField.getText().trim(), readAge(), notesField.getText().trim());

            refreshTable();
            clearForm();
            JOptionPane.showMessageDialog(this, "Patient updated.");
        } catch (ClinicException ex) {
            showError(ex.getMessage());
        }
    }

    private void clearForm() {
        idField.setText("");
        idField.setEditable(true);
        nameField.setText("");
        contactField.setText("");
        ageField.setText("");
        notesField.setText("");
        selectedId = null;
        table.clearSelection();
    }

    // -----------------------------------------------------
    //  Helpers
    // -----------------------------------------------------
    // Turn the typed age into a number, or explain what is wrong
    private int readAge() throws ClinicException {
        String text = ageField.getText().trim();
        if (text.isEmpty()) {
            throw new ClinicException("Please enter the age.");
        }
        try {
            return Integer.parseInt(text);
        } catch (NumberFormatException e) {
            throw new ClinicException("Age must be a whole number.");
        }
    }

    // Reload the table from the manager (respecting the search box)
    private void refreshTable() {
        List<Patient> list = manager.searchPatientsByName(searchField.getText());
        tableModel.setRowCount(0);
        for (Patient p : list) {
            tableModel.addRow(new Object[]{
                p.getId(),
                p.getName(),
                p.getContactNumber(),
                p.getAge(),
                p.getNotes()
            });
        }
    }

    // Copy the clicked table row into the form so it can be edited
    private void loadSelectedPatient() {
        int row = table.getSelectedRow();
        if (row < 0) {
            return;
        }
        String id = (String) tableModel.getValueAt(row, 0);
        Patient p = manager.findPatientById(id);
        if (p == null) {
            return;
        }
        selectedId = p.getId();
        idField.setText(p.getId());
        idField.setEditable(false);      // the ID cannot be changed after it is created
        nameField.setText(p.getName());
        contactField.setText(p.getContactNumber());
        ageField.setText(String.valueOf(p.getAge()));
        notesField.setText(p.getNotes());
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Cannot save", JOptionPane.ERROR_MESSAGE);
    }
}
