package gui;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import model.Appointment;
import model.ClinicException;
import service.ClinicManager;

public class mainWindow extends JFrame {

    // =====================================================
    //  CHANGE COLORS AND FONTS HERE
    // =====================================================
    static final Color SIDEBAR_COLOR = new Color(33, 47, 61);
    static final Color SIDEBAR_ACTIVE_COLOR = new Color(46, 134, 193);
    static final Color EXIT_COLOR = new Color(176, 58, 46);
    static final Color PAGE_COLOR = new Color(244, 246, 248);
    static final Color BORDER_COLOR = new Color(218, 222, 227);
    static final Color MUTED_TEXT = new Color(110, 120, 130);

    static final Font TITLE_FONT = new Font("Segoe UI", Font.BOLD, 26);
    static final Font HEADING_FONT = new Font("Segoe UI", Font.BOLD, 16);
    static final Font NORMAL_FONT = new Font("Segoe UI", Font.PLAIN, 14);
    static final Font BOLD_FONT = new Font("Segoe UI", Font.BOLD, 14);

    // =====================================================
    //  SCREEN NAMES (these are also the sidebar button labels)
    // =====================================================
    private static final String HOME = "Home";
    private static final String PATIENTS = "Patients";
    private static final String DOCTORS = "Doctors";
    private static final String BOOK = "Book Appointment";
    private static final String APPOINTMENTS = "Appointments";

    // The GUI only talks to the manager, never to the lists directly.
    private final ClinicManager manager = new ClinicManager();

    private final CardLayout cards = new CardLayout();
    private final JPanel content = new JPanel(cards);
    private final Map<String, JButton> navButtons = new LinkedHashMap<>();

    // Home screen parts that change when data changes
    private final JLabel dateLabel = new JLabel();
    private final JLabel patientsCount = new JLabel("0");
    private final JLabel doctorsCount = new JLabel("0");
    private final JLabel bookedCount = new JLabel("0");
    private final JLabel todayCount = new JLabel("0");
    private JLabel todayTitle;
    private DefaultTableModel todayModel;

    // Screens that reload their data every time they are opened
    private DoctorsPanel doctorsPanel;
    private BookPanel bookPanel;
    private AppointmentsPanel appointmentsPanel;

    public mainWindow() {
        super("Clinic Appointment System");   // CHANGE: window title
        startManager();
        buildWindow();
        showScreen(HOME);
    }

    // -----------------------------------------------------
    //  Startup
    // -----------------------------------------------------
    private void startManager() {
        try {
            manager.load();
            manager.addSampleDoctorsIfEmpty();
        } catch (ClinicException e) {
            JOptionPane.showMessageDialog(null, e.getMessage(),
                    "Could not load data", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void buildWindow() {
        setSize(1100, 680);                   // CHANGE: window size
        setMinimumSize(new Dimension(900, 560));
        setLocationRelativeTo(null);
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                confirmExit();
            }
        });

        content.setBackground(PAGE_COLOR);
        content.add(buildHomeScreen(), HOME);
        content.add(new PatientsPanel(manager), PATIENTS);
        doctorsPanel = new DoctorsPanel(manager);
        bookPanel = new BookPanel(manager);
        content.add(doctorsPanel, DOCTORS);
        content.add(bookPanel, BOOK);
        appointmentsPanel = new AppointmentsPanel(manager);
        content.add(appointmentsPanel, APPOINTMENTS);

        setLayout(new BorderLayout());
        add(buildSidebar(), BorderLayout.WEST);
        add(content, BorderLayout.CENTER);
    }

    // -----------------------------------------------------
    //  Sidebar (left menu)
    // -----------------------------------------------------
    private JPanel buildSidebar() {
        JPanel side = new JPanel();
        side.setLayout(new BoxLayout(side, BoxLayout.Y_AXIS));
        side.setBackground(SIDEBAR_COLOR);
        side.setPreferredSize(new Dimension(220, 0));   // CHANGE: sidebar width

        JLabel brand = new JLabel("Clinic Appointments");   // CHANGE: name shown on top
        brand.setFont(new Font("Segoe UI", Font.BOLD, 18));
        brand.setForeground(Color.WHITE);
        brand.setBorder(new EmptyBorder(26, 24, 26, 10));
        brand.setAlignmentX(Component.LEFT_ALIGNMENT);
        side.add(brand);

        String[] screens = {HOME, PATIENTS, DOCTORS, BOOK, APPOINTMENTS};
        for (String name : screens) {
            JButton button = makeNavButton(name);
            button.addActionListener(e -> showScreen(name));
            navButtons.put(name, button);
            side.add(button);
        }

        side.add(Box.createVerticalGlue());

        JButton exit = makeNavButton("Exit");
        exit.setBackground(EXIT_COLOR);
        exit.addActionListener(e -> confirmExit());
        side.add(exit);

        return side;
    }

    private JButton makeNavButton(String text) {
        JButton b = new JButton(text);
        b.setFont(NORMAL_FONT);
        b.setForeground(Color.WHITE);
        b.setBackground(SIDEBAR_COLOR);
        b.setOpaque(true);
        b.setBorderPainted(false);
        b.setFocusPainted(false);
        b.setHorizontalAlignment(SwingConstants.LEFT);
        b.setBorder(new EmptyBorder(0, 24, 0, 0));
        b.setAlignmentX(Component.LEFT_ALIGNMENT);
        b.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        b.setPreferredSize(new Dimension(220, 46));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    // Switch screens and highlight the active menu button
    private void showScreen(String name) {
        cards.show(content, name);
        for (Map.Entry<String, JButton> entry : navButtons.entrySet()) {
            boolean active = entry.getKey().equals(name);
            entry.getValue().setBackground(active ? SIDEBAR_ACTIVE_COLOR : SIDEBAR_COLOR);
        }
        if (HOME.equals(name)) {
            refreshHome();
        }
        if (DOCTORS.equals(name)) {
            doctorsPanel.refresh();
        }
        if (BOOK.equals(name)) {
            bookPanel.refresh();
        }
        if (APPOINTMENTS.equals(name)) {
            appointmentsPanel.refresh();
        }
    }

    // -----------------------------------------------------
    //  Home screen
    // -----------------------------------------------------
    private JPanel buildHomeScreen() {
        JPanel page = new JPanel(new BorderLayout(0, 20));
        page.setBackground(PAGE_COLOR);
        page.setBorder(new EmptyBorder(28, 32, 28, 32));

        // Title + today's date
        JPanel header = new JPanel(new GridLayout(2, 1));
        header.setOpaque(false);
        JLabel title = new JLabel("Home");
        title.setFont(TITLE_FONT);
        dateLabel.setFont(NORMAL_FONT);
        dateLabel.setForeground(MUTED_TEXT);
        header.add(title);
        header.add(dateLabel);
        page.add(header, BorderLayout.NORTH);

        JPanel body = new JPanel(new BorderLayout(0, 20));
        body.setOpaque(false);

        // Four count cards
        JPanel stats = new JPanel(new GridLayout(1, 4, 16, 0));
        stats.setOpaque(false);
        stats.add(makeStatCard("Patients", patientsCount));
        stats.add(makeStatCard("Doctors", doctorsCount));
        stats.add(makeStatCard("Booked appointments", bookedCount));
        stats.add(makeStatCard("Appointments today", todayCount));
        body.add(stats, BorderLayout.NORTH);

        // Today's appointments table
        todayTitle = new JLabel("Today's appointments");
        todayTitle.setFont(HEADING_FONT);

        String[] columns = {"ID", "Time", "Patient", "Doctor", "Type", "Status"};
        todayModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable table = new JTable(todayModel);
        styleTable(table);
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(BORDER_COLOR));
        scroll.getViewport().setBackground(Color.WHITE);

        JPanel tableBox = new JPanel(new BorderLayout(0, 8));
        tableBox.setOpaque(false);
        tableBox.add(todayTitle, BorderLayout.NORTH);
        tableBox.add(scroll, BorderLayout.CENTER);
        body.add(tableBox, BorderLayout.CENTER);

        page.add(body, BorderLayout.CENTER);
        return page;
    }

    private JPanel makeStatCard(String label, JLabel valueLabel) {
        valueLabel.setFont(new Font("Segoe UI", Font.BOLD, 30));
        JLabel name = new JLabel(label);
        name.setFont(NORMAL_FONT);
        name.setForeground(MUTED_TEXT);

        JPanel card = new JPanel(new GridLayout(2, 1, 0, 4));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_COLOR),
                new EmptyBorder(14, 18, 14, 18)));
        card.add(valueLabel);
        card.add(name);
        return card;
    }

    static void styleTable(JTable table) {
        table.setFont(NORMAL_FONT);
        table.setRowHeight(28);
        table.setShowVerticalLines(false);
        table.setGridColor(BORDER_COLOR);
        table.setFillsViewportHeight(true);
        table.getTableHeader().setFont(BOLD_FONT);
        table.getTableHeader().setReorderingAllowed(false);
    }

    // Reload the numbers and the table from the manager
    private void refreshHome() {
        LocalDate today = LocalDate.now();
        dateLabel.setText(today.format(DateTimeFormatter.ofPattern("EEEE, MMMM d, yyyy")));

        List<Appointment> todays = new ArrayList<>(manager.filterAppointments(null, today, null));
        todays.sort((a, b) -> a.getTime().compareTo(b.getTime()));

        patientsCount.setText(String.valueOf(manager.getPatients().size()));
        doctorsCount.setText(String.valueOf(manager.getDoctors().size()));
        bookedCount.setText(String.valueOf(
                manager.filterAppointments(null, null, Appointment.BOOKED).size()));
        todayCount.setText(String.valueOf(todays.size()));

        todayTitle.setText("Today's appointments (" + todays.size() + ")");
        todayModel.setRowCount(0);
        for (Appointment a : todays) {
            todayModel.addRow(new Object[]{
                a.getId(),
                a.getTime().toString(),
                a.getPatient().getName(),
                a.getDoctor().getName(),
                a.getType(),
                a.getStatus()
            });
        }
    }

    // -----------------------------------------------------
    //  Exit
    // -----------------------------------------------------
    private void confirmExit() {
        int answer = JOptionPane.showConfirmDialog(this,
                "Exit the Clinic Appointment System?\nYour data is already saved.",
                "Exit", JOptionPane.YES_NO_OPTION);
        if (answer == JOptionPane.YES_OPTION) {
            dispose();
            System.exit(0);
        }
    }

    // -----------------------------------------------------
    //  Program starts here
    // -----------------------------------------------------
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new mainWindow().setVisible(true));
    }
}