package storage;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import model.Appointment;
import model.ClinicException;
import model.Consultation;
import model.Doctor;
import model.FollowUpAppointment;
import model.Patient;

/**
 * The filing cabinet. Reads and writes the three text files.
 * Nothing else in the project touches files.
 *
 * patients.txt:     id|name|contact|age|notes
 * doctors.txt:      id|name|contact|specialization|rate
 * appointments.txt: id|patientId|doctorId|date|time|type|status
 */
public class FileStorage {
    private final Path folder;
    private final Path patientFile;
    private final Path doctorFile;
    private final Path appointmentFile;

    public FileStorage() {
        this("data");
    }

    public FileStorage(String folderName) {
        folder = Paths.get(folderName);
        patientFile = folder.resolve("patients.txt");
        doctorFile = folder.resolve("doctors.txt");
        appointmentFile = folder.resolve("appointments.txt");
    }

    // ---------- SAVE ----------

    public void saveAll(List<Patient> patients, List<Doctor> doctors,
            List<Appointment> appointments) throws ClinicException {
        try {
            Files.createDirectories(folder);

            List<String> lines = new ArrayList<>();
            for (Patient p : patients) {
                lines.add(join(p.getId(), p.getName(), p.getContactNumber(),
                        String.valueOf(p.getAge()), p.getNotes()));
            }
            Files.write(patientFile, lines, StandardCharsets.UTF_8);

            lines = new ArrayList<>();
            for (Doctor d : doctors) {
                lines.add(join(d.getId(), d.getName(), d.getContactNumber(),
                        d.getSpecialization(), String.valueOf(d.getConsultationRate())));
            }
            Files.write(doctorFile, lines, StandardCharsets.UTF_8);

            lines = new ArrayList<>();
            for (Appointment a : appointments) {
                lines.add(a.toFileLine());
            }
            Files.write(appointmentFile, lines, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new ClinicException("Could not save the data files: " + e.getMessage());
        }
    }

    // ---------- LOAD ----------

    public List<Patient> loadPatients() throws ClinicException {
        List<Patient> result = new ArrayList<>();
        for (String line : readLines(patientFile)) {
            String[] p = line.split("\\|", -1);
            if (p.length < 5) {
                continue; // skip a broken line
            }
            try {
                result.add(new Patient(p[0], p[1], p[2], Integer.parseInt(p[3].trim()), p[4]));
            } catch (ClinicException | NumberFormatException e) {
                // skip a line with bad data instead of crashing the whole app
            }
        }
        return result;
    }

    public List<Doctor> loadDoctors() throws ClinicException {
        List<Doctor> result = new ArrayList<>();
        for (String line : readLines(doctorFile)) {
            String[] p = line.split("\\|", -1);
            if (p.length < 5) {
                continue;
            }
            try {
                result.add(new Doctor(p[0], p[1], p[2], p[3], Double.parseDouble(p[4].trim())));
            } catch (ClinicException | NumberFormatException e) {
                // skip bad line
            }
        }
        return result;
    }

    /**
     * Appointments store only the patient id and doctor id,
     * so we look them up in the lists that were already loaded.
     */
    public List<Appointment> loadAppointments(List<Patient> patients,
            List<Doctor> doctors) throws ClinicException {
        List<Appointment> result = new ArrayList<>();
        for (String line : readLines(appointmentFile)) {
            String[] p = line.split("\\|", -1);
            if (p.length < 7) {
                continue;
            }
            Patient patient = findPatient(patients, p[1]);
            Doctor doctor = findDoctor(doctors, p[2]);
            if (patient == null || doctor == null) {
                continue; // its patient or doctor no longer exists
            }
            try {
                LocalDate date = LocalDate.parse(p[3]);
                LocalTime time = LocalTime.parse(p[4]);
                String type = p[5];
                String status = p[6];
                if ("Consultation".equals(type)) {
                    result.add(new Consultation(p[0], patient, doctor, date, time, status));
                } else if ("Follow-up".equals(type)) {
                    result.add(new FollowUpAppointment(p[0], patient, doctor, date, time, status));
                }
            } catch (ClinicException | RuntimeException e) {
                // bad date/time/status: skip the line
            }
        }
        return result;
    }

    // ---------- helpers ----------

    private List<String> readLines(Path file) throws ClinicException {
        List<String> result = new ArrayList<>();
        if (!Files.exists(file)) {
            return result; // first run: no files yet
        }
        try {
            for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                if (!line.trim().isEmpty()) {
                    result.add(line);
                }
            }
        } catch (IOException e) {
            throw new ClinicException("Could not read " + file.getFileName() + ": " + e.getMessage());
        }
        return result;
    }

    private String join(String... values) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < values.length; i++) {
            if (i > 0) {
                sb.append('|');
            }
            sb.append(clean(values[i]));
        }
        return sb.toString();
    }

    // A "|" or a line break inside a value would break the file format.
    private String clean(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("|", "/").replace("\r", " ").replace("\n", " ");
    }

    private Patient findPatient(List<Patient> list, String id) {
        for (Patient p : list) {
            if (p.getId().equalsIgnoreCase(id)) {
                return p;
            }
        }
        return null;
    }

    private Doctor findDoctor(List<Doctor> list, String id) {
        for (Doctor d : list) {
            if (d.getId().equalsIgnoreCase(id)) {
                return d;
            }
        }
        return null;
    }
}
