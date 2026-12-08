package gui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.GridLayout;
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
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import model.ClinicException;
import model.Doctor;
import service.ClinicManager;

/**
 * The Doctors screen: a form with an Add button on the left, a read-only table
 * of the clinic's doctors on the right. The button follows the usual pattern:
 * read the input, call the manager, show the result or the error.
 */
public class DoctorsPanel extends JPanel {

    private final ClinicManager manager;

    // The form fields
    private final JTextField idField = new JTextField();
    private final JTextField nameField = new JTextField();
    private final JTextField contactField = new JTextField();
    private final JTextField specializationField = new JTextField();
    private final JTextField rateField = new JTextField();

    private DefaultTableModel tableModel;

    public DoctorsPanel(ClinicManager manager) {
        this.manager = manager;

        setLayout(new BorderLayout(0, 20));
        setBackground(mainWindow.PAGE_COLOR);
        setBorder(new EmptyBorder(28, 32, 28, 32));

        add(buildHeader(), BorderLayout.NORTH);

        JPanel body = new JPanel(new BorderLayout(20, 0));
        body.setOpaque(false);
        body.add(buildForm(), BorderLayout.WEST);
        body.add(buildTable(), BorderLayout.CENTER);
        add(body, BorderLayout.CENTER);

        refresh();
    }

    // -----------------------------------------------------
    //  Building the screen
    // -----------------------------------------------------
    private JPanel buildHeader() {
        JLabel title = new JLabel("Doctors");
        title.setFont(mainWindow.TITLE_FONT);
        JLabel note = new JLabel("Add doctors and see who is available at the clinic.");   // CHANGE: subtitle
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

        JLabel heading = new JLabel("New doctor");
        heading.setFont(mainWindow.HEADING_FONT);
        heading.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(heading);
        card.add(Box.createVerticalStrut(14));

        addField(card, "Doctor ID", idField);
        addField(card, "Name", nameField);
        addField(card, "Contact number", contactField);
        addField(card, "Specialization", specializationField);
        addField(card, "Consultation rate", rateField);

        JButton addButton = makeButton("Add", mainWindow.SIDEBAR_ACTIVE_COLOR);
        JButton clearButton = makeButton("Clear", new Color(127, 140, 141));
        addButton.addActionListener(e -> addClicked());
        clearButton.addActionListener(e -> clearForm());

        JPanel buttons = new JPanel(new GridLayout(1, 2, 8, 0));
        buttons.setOpaque(false);
        buttons.setAlignmentX(Component.LEFT_ALIGNMENT);
        buttons.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        buttons.add(addButton);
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

    private JScrollPane buildTable() {
        String[] columns = {"ID", "Name", "Contact", "Specialization", "Consultation rate"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable table = new JTable(tableModel);
        mainWindow.styleTable(table);

        // How wide each column starts out (same order as the columns above)
        int[] widths = {50, 170, 125, 115, 90};   // CHANGE: column widths
        for (int i = 0; i < widths.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(mainWindow.BORDER_COLOR));
        scroll.getViewport().setBackground(Color.WHITE);
        return scroll;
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
            String id = idField.getText().trim();
            if (id.isEmpty()) {
                throw new ClinicException("Please enter a doctor ID.");
            }
            Doctor doctor = new Doctor(id, nameField.getText(), contactField.getText().trim(),
                    specializationField.getText(), readRate());
            manager.addDoctor(doctor);   // the manager rejects a doctor ID that already exists

            refresh();
            clearForm();
            JOptionPane.showMessageDialog(this, "Doctor added.");
        } catch (ClinicException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                    "Cannot save", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void clearForm() {
        idField.setText("");
        nameField.setText("");
        contactField.setText("");
        specializationField.setText("");
        rateField.setText("");
    }

    // -----------------------------------------------------
    //  Helpers
    // -----------------------------------------------------
    // Turn the typed rate into a number, or explain what is wrong
    private double readRate() throws ClinicException {
        String text = rateField.getText().trim();
        if (text.isEmpty()) {
            throw new ClinicException("Please enter the consultation rate.");
        }
        try {
            double rate = Double.parseDouble(text);
            if (Double.isNaN(rate) || Double.isInfinite(rate)) {
                throw new NumberFormatException();
            }
            return rate;
        } catch (NumberFormatException e) {
            throw new ClinicException("Consultation rate must be a number, like 500 or 500.50.");
        }
    }

    // Reload the table from the manager
    public void refresh() {
        tableModel.setRowCount(0);
        for (Doctor d : manager.getDoctors()) {
            tableModel.addRow(new Object[]{
                d.getId(),
                d.getName(),
                d.getContactNumber(),
                d.getSpecialization(),
                String.format("%.2f", d.getConsultationRate())
            });
        }
    }
}
