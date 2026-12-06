package gui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.GridLayout;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import model.Doctor;
import service.ClinicManager;

/**
 * The Doctors screen: a read-only table of the clinic's doctors.
 */
public class DoctorsPanel extends JPanel {

    private final ClinicManager manager;
    private DefaultTableModel tableModel;

    public DoctorsPanel(ClinicManager manager) {
        this.manager = manager;

        setLayout(new BorderLayout(0, 20));
        setBackground(mainWindow.PAGE_COLOR);
        setBorder(new EmptyBorder(28, 32, 28, 32));

        add(buildHeader(), BorderLayout.NORTH);
        add(buildTable(), BorderLayout.CENTER);

        refresh();
    }

    private JPanel buildHeader() {
        JLabel title = new JLabel("Doctors");
        title.setFont(mainWindow.TITLE_FONT);
        JLabel note = new JLabel("Doctors available at the clinic.");   // CHANGE: subtitle
        note.setFont(mainWindow.NORMAL_FONT);
        note.setForeground(mainWindow.MUTED_TEXT);

        JPanel header = new JPanel(new GridLayout(2, 1));
        header.setOpaque(false);
        header.add(title);
        header.add(note);
        return header;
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

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(mainWindow.BORDER_COLOR));
        scroll.getViewport().setBackground(Color.WHITE);
        return scroll;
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