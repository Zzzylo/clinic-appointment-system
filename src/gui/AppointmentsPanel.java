package gui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import model.Appointment;
import model.ClinicException;
import model.Doctor;
import service.ClinicManager;

/**
 * The Appointments screen: filters on top, a table in the middle,
 * Reschedule / Cancel / Mark Completed buttons at the bottom.
 * Every button follows the usual pattern: read the input, call the manager,
 * show the result or the error.
 */
public class AppointmentsPanel extends JPanel {

    private static final String ALL_DOCTORS = "All doctors";
    private static final String ALL_STATUSES = "All statuses";

    private final ClinicManager manager;

    // The filters
    private final JComboBox<Object> doctorBox = new JComboBox<>();
    private final JTextField dateField = new JTextField();
    private final JComboBox<String> statusBox = new JComboBox<>(new String[]{
        ALL_STATUSES, Appointment.BOOKED, Appointment.COMPLETED, Appointment.CANCELLED});

    private DefaultTableModel tableModel;
    private JTable table;

    // The appointments currently shown in the table, in the same order as the rows.
    // When a row is selected, we find its appointment in this list.
    private List<Appointment> shown = new ArrayList<>();

    public AppointmentsPanel(ClinicManager manager) {
        this.manager = manager;

        setLayout(new BorderLayout(0, 16));
        setBackground(mainWindow.PAGE_COLOR);
        setBorder(new EmptyBorder(28, 32, 28, 32));

        doctorBox.setRenderer(new BookPanel.ItemRenderer());

        add(buildHeader(), BorderLayout.NORTH);

        JPanel middle = new JPanel(new BorderLayout(0, 12));
        middle.setOpaque(false);
        middle.add(buildFilterBar(), BorderLayout.NORTH);
        middle.add(buildTable(), BorderLayout.CENTER);
        add(middle, BorderLayout.CENTER);

        add(buildActionButtons(), BorderLayout.SOUTH);

        refresh();
    }

    // -----------------------------------------------------
    //  Building the screen
    // -----------------------------------------------------
    private JPanel buildHeader() {
        JLabel title = new JLabel("Appointments");
        title.setFont(mainWindow.TITLE_FONT);
        JLabel note = new JLabel("Filter, reschedule, cancel or complete appointments.");   // CHANGE: subtitle
        note.setFont(mainWindow.NORMAL_FONT);
        note.setForeground(mainWindow.MUTED_TEXT);

        JPanel header = new JPanel(new GridLayout(2, 1));
        header.setOpaque(false);
        header.add(title);
        header.add(note);
        return header;
    }

    // The white bar with the doctor / date / status filters and the Filter + Reset buttons
    private JPanel buildFilterBar() {
        JPanel bar = new JPanel(new GridBagLayout());
        bar.setBackground(Color.WHITE);
        bar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(mainWindow.BORDER_COLOR),
                new EmptyBorder(12, 14, 12, 14)));

        JButton filterButton = makeButton("Filter", mainWindow.SIDEBAR_ACTIVE_COLOR);
        JButton resetButton = makeButton("Reset", new Color(127, 140, 141));
        filterButton.setPreferredSize(new Dimension(90, 32));   // CHANGE: filter button size
        resetButton.setPreferredSize(new Dimension(90, 32));
        filterButton.addActionListener(e -> applyFilter());
        resetButton.addActionListener(e -> resetFilter());
        dateField.addActionListener(e -> applyFilter());   // pressing Enter in the date box also filters

        JPanel buttons = new JPanel(new GridLayout(1, 2, 8, 0));
        buttons.setOpaque(false);
        buttons.add(filterButton);
        buttons.add(resetButton);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(0, 0, 0, 12);

        gbc.gridx = 0;
        gbc.weightx = 1.6;
        bar.add(labeled("Doctor", doctorBox), gbc);
        gbc.gridx = 1;
        gbc.weightx = 1.0;
        bar.add(labeled("Date (yyyy-MM-dd)", dateField), gbc);
        gbc.gridx = 2;
        gbc.weightx = 1.0;
        bar.add(labeled("Status", statusBox), gbc);
        gbc.gridx = 3;
        gbc.weightx = 0.0;
        gbc.insets = new Insets(0, 0, 0, 0);
        JPanel buttonCell = labeled(" ", buttons);
        buttons.setPreferredSize(new Dimension(190, 32));   // keep the two buttons wide enough for their text
        bar.add(buttonCell, gbc);

        return bar;
    }

    // A small label on top of an input
    private JPanel labeled(String text, JComponent input) {
        JLabel label = new JLabel(text);
        label.setFont(mainWindow.NORMAL_FONT);
        label.setForeground(mainWindow.MUTED_TEXT);
        input.setFont(mainWindow.NORMAL_FONT);
        input.setPreferredSize(new Dimension(100, 32));

        JPanel box = new JPanel(new BorderLayout(0, 4));
        box.setOpaque(false);
        box.add(label, BorderLayout.NORTH);
        box.add(input, BorderLayout.CENTER);
        return box;
    }

    private JScrollPane buildTable() {
        String[] columns = {"ID", "Date", "Time", "Patient", "Doctor", "Type", "Status", "Fee"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        table = new JTable(tableModel);
        mainWindow.styleTable(table);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        // How wide each column starts out (same order as the columns above)
        int[] widths = {60, 100, 90, 170, 160, 110, 90, 80};   // CHANGE: column widths
        for (int i = 0; i < widths.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(mainWindow.BORDER_COLOR));
        scroll.getViewport().setBackground(Color.WHITE);
        return scroll;
    }

    private JPanel buildActionButtons() {
        JButton rescheduleButton = makeButton("Reschedule", mainWindow.SIDEBAR_COLOR);
        JButton cancelButton = makeButton("Cancel Appointment", mainWindow.EXIT_COLOR);
        JButton completeButton = makeButton("Mark Completed", new Color(39, 174, 96));
        rescheduleButton.addActionListener(e -> rescheduleClicked());
        cancelButton.addActionListener(e -> cancelClicked());
        completeButton.addActionListener(e -> completeClicked());

        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        row.setOpaque(false);
        row.add(rescheduleButton);
        row.add(cancelButton);
        row.add(completeButton);
        return row;
    }

    private JButton makeButton(String text, Color color) {
        JButton b = new JButton(text);
        b.setFont(mainWindow.BOLD_FONT);
        b.setForeground(Color.WHITE);
        b.setBackground(color);
        b.setOpaque(true);
        b.setBorderPainted(false);
        b.setFocusPainted(false);
        b.setPreferredSize(new Dimension(190, 38));   // CHANGE: button size
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    // -----------------------------------------------------
    //  What the buttons do
    // -----------------------------------------------------
    private void rescheduleClicked() {
        try {
            Appointment appointment = selectedAppointment();

            // A small pop-up form asking for the new date and time
            JTextField newDate = new JTextField(appointment.getDate().toString());
            JComboBox<LocalTime> newTime = new JComboBox<>();
            BookPanel.addTimeSlots(newTime);
            newTime.setRenderer(new BookPanel.ItemRenderer());
            newTime.setSelectedItem(appointment.getTime());

            JPanel form = new JPanel(new GridLayout(4, 1, 0, 6));
            form.add(new JLabel("New date (yyyy-MM-dd)"));
            form.add(newDate);
            form.add(new JLabel("New time"));
            form.add(newTime);

            int answer = JOptionPane.showConfirmDialog(this, form,
                    "Reschedule " + appointment.getId(),
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (answer != JOptionPane.OK_OPTION) {
                return;
            }

            LocalDate date = parseDate(newDate.getText());
            manager.rescheduleAppointment(appointment, date, (LocalTime) newTime.getSelectedItem());

            applyFilter();
            JOptionPane.showMessageDialog(this, "Appointment rescheduled.");
        } catch (ClinicException ex) {
            showError(ex.getMessage());
        }
    }

    private void cancelClicked() {
        try {
            Appointment appointment = selectedAppointment();
            int answer = JOptionPane.showConfirmDialog(this,
                    "Cancel appointment " + appointment.getId() + "?\n" + appointment.getSummary(),
                    "Cancel appointment", JOptionPane.YES_NO_OPTION);
            if (answer != JOptionPane.YES_OPTION) {
                return;
            }
            manager.cancelAppointment(appointment);

            applyFilter();
            JOptionPane.showMessageDialog(this, "Appointment cancelled.");
        } catch (ClinicException ex) {
            showError(ex.getMessage());
        }
    }

    private void completeClicked() {
        try {
            Appointment appointment = selectedAppointment();
            manager.completeAppointment(appointment);

            applyFilter();
            JOptionPane.showMessageDialog(this, "Appointment marked as completed.");
        } catch (ClinicException ex) {
            showError(ex.getMessage());
        }
    }

    private void resetFilter() {
        doctorBox.setSelectedIndex(0);
        dateField.setText("");
        statusBox.setSelectedIndex(0);
        applyFilter();
    }

    // -----------------------------------------------------
    //  Helpers
    // -----------------------------------------------------
    // Reload the doctor list, then the table (called each time this screen opens)
    public void refresh() {
        Object oldChoice = doctorBox.getSelectedItem();

        doctorBox.removeAllItems();
        doctorBox.addItem(ALL_DOCTORS);
        for (Doctor d : manager.getDoctors()) {
            doctorBox.addItem(d);
        }
        if (oldChoice != null) {
            doctorBox.setSelectedItem(oldChoice);   // keep the earlier choice if it still exists
        }
        applyFilter();
    }

    // Ask the manager for the appointments that match the filters and show them
    private void applyFilter() {
        try {
            Object doctorChoice = doctorBox.getSelectedItem();
            Doctor doctor = (doctorChoice instanceof Doctor) ? (Doctor) doctorChoice : null;

            LocalDate date = null;
            if (!dateField.getText().trim().isEmpty()) {
                date = parseDate(dateField.getText());
            }

            String status = null;
            if (statusBox.getSelectedIndex() > 0) {
                status = (String) statusBox.getSelectedItem();
            }

            shown = new ArrayList<>(manager.filterAppointments(doctor, date, status));
            shown.sort(Comparator.comparing(Appointment::getDate)
                    .thenComparing(Appointment::getTime));

            tableModel.setRowCount(0);
            for (Appointment a : shown) {
                tableModel.addRow(new Object[]{
                    a.getId(),
                    a.getDate().toString(),
                    a.getTime().format(BookPanel.ItemRenderer.TIME_FORMAT),
                    a.getPatient().getName(),
                    a.getDoctor().getName(),
                    a.getType(),
                    a.getStatus(),
                    String.format("%.2f", a.computeFee())
                });
            }
        } catch (ClinicException ex) {
            showError(ex.getMessage());
        }
    }

    // Turn typed text like 2026-12-10 into a LocalDate, or explain what is wrong
    private LocalDate parseDate(String text) throws ClinicException {
        String trimmed = text.trim();
        if (trimmed.isEmpty()) {
            throw new ClinicException("Please enter a date.");
        }
        try {
            return LocalDate.parse(trimmed);
        } catch (DateTimeParseException e) {
            throw new ClinicException("Please type the date like 2026-12-10 (year-month-day).");
        }
    }

    // The appointment for the row the user clicked
    private Appointment selectedAppointment() throws ClinicException {
        int row = table.getSelectedRow();
        if (row < 0 || row >= shown.size()) {
            throw new ClinicException("Please click an appointment in the table first.");
        }
        return shown.get(row);
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Cannot do that", JOptionPane.ERROR_MESSAGE);
    }
}