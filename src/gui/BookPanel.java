package gui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import model.Appointment;
import model.ClinicException;
import model.Consultation;
import model.Doctor;
import model.FollowUpAppointment;
import model.Patient;
import service.ClinicManager;

/**
 * The Book Appointment screen.
 * The button follows the usual pattern: read the input, call the manager,
 * show the result or the error.
 */
public class BookPanel extends JPanel {

    private final ClinicManager manager;

    private final JComboBox<Patient> patientBox = new JComboBox<>();
    private final JComboBox<Doctor> doctorBox = new JComboBox<>();
    private final JTextField dateField = new JTextField();
    private final JComboBox<LocalTime> timeBox = new JComboBox<>();
    private final JRadioButton consultationRadio = new JRadioButton("Consultation", true);
    private final JRadioButton followUpRadio = new JRadioButton("Follow-up");
    private final JLabel feeLabel = new JLabel("Fee: -");

    public BookPanel(ClinicManager manager) {
        this.manager = manager;

        setLayout(new BorderLayout(0, 20));
        setBackground(mainWindow.PAGE_COLOR);
        setBorder(new EmptyBorder(28, 32, 28, 32));

        addTimeSlots(timeBox);
        dateField.setText(LocalDate.now().toString());   // shows like 2026-12-05

        add(buildHeader(), BorderLayout.NORTH);

        JPanel body = new JPanel(new BorderLayout());
        body.setOpaque(false);
        body.add(buildForm(), BorderLayout.WEST);
        add(body, BorderLayout.CENTER);

        refresh();
    }

    // -----------------------------------------------------
    //  Building the screen
    // -----------------------------------------------------
    private JPanel buildHeader() {
        JLabel title = new JLabel("Book Appointment");
        title.setFont(mainWindow.TITLE_FONT);
        JLabel note = new JLabel("Choose a patient, a doctor, a date and a time.");   // CHANGE: subtitle
        note.setFont(mainWindow.NORMAL_FONT);
        note.setForeground(mainWindow.MUTED_TEXT);

        JPanel header = new JPanel(new GridLayout(2, 1));
        header.setOpaque(false);
        header.add(title);
        header.add(note);
        return header;
    }

    // The time choices: every 30 minutes from 8:00 AM to 5:00 PM.
    // The Appointments screen (Reschedule) uses this too.
    static void addTimeSlots(JComboBox<LocalTime> box) {   // CHANGE: opening hours and slot length
        LocalTime time = LocalTime.of(8, 0);
        while (!time.isAfter(LocalTime.of(17, 0))) {
            box.addItem(time);
            time = time.plusMinutes(30);
        }
    }

    private JPanel buildForm() {
        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(mainWindow.BORDER_COLOR),
                new EmptyBorder(18, 18, 18, 18)));
        card.setPreferredSize(new Dimension(420, 0));   // CHANGE: form width

        JLabel heading = new JLabel("Appointment details");
        heading.setFont(mainWindow.HEADING_FONT);
        heading.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(heading);
        card.add(Box.createVerticalStrut(14));

        // The three drop-down lists share one renderer that decides how each item looks
        patientBox.setRenderer(new ItemRenderer());
        doctorBox.setRenderer(new ItemRenderer());
        timeBox.setRenderer(new ItemRenderer());

        addRow(card, "Patient", patientBox);
        addRow(card, "Doctor", doctorBox);
        addRow(card, "Date (yyyy-MM-dd)", dateField);
        addRow(card, "Time", timeBox);

        // Type: two radio buttons, only one can be chosen
        JLabel typeLabel = new JLabel("Type");
        typeLabel.setFont(mainWindow.NORMAL_FONT);
        typeLabel.setForeground(mainWindow.MUTED_TEXT);
        typeLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(typeLabel);
        card.add(Box.createVerticalStrut(4));

        ButtonGroup group = new ButtonGroup();
        group.add(consultationRadio);
        group.add(followUpRadio);
        JPanel radios = new JPanel(new GridLayout(1, 2));
        radios.setOpaque(false);
        radios.setAlignmentX(Component.LEFT_ALIGNMENT);
        radios.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
        for (JRadioButton r : new JRadioButton[]{consultationRadio, followUpRadio}) {
            r.setFont(mainWindow.NORMAL_FONT);
            r.setOpaque(false);
            r.setFocusPainted(false);
            r.addActionListener(e -> updateFee());
            radios.add(r);
        }
        card.add(radios);
        card.add(Box.createVerticalStrut(16));

        // Live fee preview
        feeLabel.setFont(mainWindow.HEADING_FONT);
        feeLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(feeLabel);
        card.add(Box.createVerticalStrut(16));

        // Changing the patient or doctor also changes the fee
        patientBox.addActionListener(e -> updateFee());
        doctorBox.addActionListener(e -> updateFee());

        JButton bookButton = makeButton("Book Appointment", mainWindow.SIDEBAR_ACTIVE_COLOR);
        bookButton.addActionListener(e -> bookClicked());
        bookButton.setAlignmentX(Component.LEFT_ALIGNMENT);
        bookButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        card.add(bookButton);

        card.add(Box.createVerticalGlue());
        return card;
    }

    // One label + one input (text box or drop-down), stacked inside the form
    private void addRow(JPanel card, String labelText, JComponent input) {
        JLabel label = new JLabel(labelText);
        label.setFont(mainWindow.NORMAL_FONT);
        label.setForeground(mainWindow.MUTED_TEXT);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);

        input.setFont(mainWindow.NORMAL_FONT);
        input.setAlignmentX(Component.LEFT_ALIGNMENT);
        input.setPreferredSize(new Dimension(100, 32));
        input.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));

        card.add(label);
        card.add(Box.createVerticalStrut(4));
        card.add(input);
        card.add(Box.createVerticalStrut(12));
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
    //  What the button does
    // -----------------------------------------------------
    private void bookClicked() {
        try {
            Patient patient = (Patient) patientBox.getSelectedItem();
            Doctor doctor = (Doctor) doctorBox.getSelectedItem();
            LocalDate date = readDate();
            LocalTime time = (LocalTime) timeBox.getSelectedItem();
            String type = consultationRadio.isSelected() ? "Consultation" : "Follow-up";

            // The manager checks the rules (past date, doctor already booked, ...)
            Appointment appointment = manager.bookAppointment(patient, doctor, date, time, type);

            JOptionPane.showMessageDialog(this,
                    "Appointment booked!\n"
                    + appointment.getSummary() + "\n"
                    + "Date: " + appointment.getDate() + "  Time: "
                    + appointment.getTime().format(ItemRenderer.TIME_FORMAT) + "\n"
                    + String.format("Fee: PHP %.2f", appointment.computeFee()));
        } catch (ClinicException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                    "Cannot book", JOptionPane.ERROR_MESSAGE);
        }
    }

    // -----------------------------------------------------
    //  Helpers
    // -----------------------------------------------------
    // Turn the typed date (2026-12-10) into a LocalDate, or explain what is wrong
    private LocalDate readDate() throws ClinicException {
        String text = dateField.getText().trim();
        if (text.isEmpty()) {
            throw new ClinicException("Please enter a date.");
        }
        try {
            return LocalDate.parse(text);
        } catch (DateTimeParseException e) {
            throw new ClinicException("Please type the date like 2026-12-10 (year-month-day).");
        }
    }

    // Reload the patient and doctor lists from the manager (called each time this screen opens)
    public void refresh() {
        Object oldPatient = patientBox.getSelectedItem();
        Object oldDoctor = doctorBox.getSelectedItem();

        patientBox.removeAllItems();
        for (Patient p : manager.getPatients()) {
            patientBox.addItem(p);
        }
        doctorBox.removeAllItems();
        for (Doctor d : manager.getDoctors()) {
            doctorBox.addItem(d);
        }

        // Keep the earlier choice if it is still in the list
        if (oldPatient != null) {
            patientBox.setSelectedItem(oldPatient);
        }
        if (oldDoctor != null) {
            doctorBox.setSelectedItem(oldDoctor);
        }
        updateFee();
    }

    // Show the fee for the chosen doctor and type.
    // We create a temporary appointment just to ask it for its fee:
    // each type (Consultation / Follow-up) works out its own fee.
    private void updateFee() {
        Patient patient = (Patient) patientBox.getSelectedItem();
        Doctor doctor = (Doctor) doctorBox.getSelectedItem();
        if (patient == null || doctor == null) {
            feeLabel.setText("Fee: -");
            return;
        }
        try {
            Appointment preview;
            if (consultationRadio.isSelected()) {
                preview = new Consultation("PREVIEW", patient, doctor, LocalDate.now(), LocalTime.NOON);
            } else {
                preview = new FollowUpAppointment("PREVIEW", patient, doctor, LocalDate.now(), LocalTime.NOON);
            }
            feeLabel.setText(String.format("Fee: PHP %.2f", preview.computeFee()));
        } catch (ClinicException e) {
            feeLabel.setText("Fee: -");
        }
    }

    // -----------------------------------------------------
    //  Decides how each item looks inside the drop-down lists
    // -----------------------------------------------------
    static class ItemRenderer extends DefaultListCellRenderer {

        static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("h:mm a");

        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value,
                int index, boolean isSelected, boolean cellHasFocus) {
            super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
            if (value instanceof Patient) {
                Patient p = (Patient) value;
                setText(p.getId() + " - " + p.getName());
            } else if (value instanceof Doctor) {
                Doctor d = (Doctor) value;
                setText(d.getName() + " (" + d.getSpecialization() + ")");
            } else if (value instanceof LocalTime) {
                setText(((LocalTime) value).format(TIME_FORMAT));
            }
            return this;
        }
    }
}