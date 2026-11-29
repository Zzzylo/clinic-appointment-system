package Model;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;


public class ClinicManager {
    private ArrayList<Patient> patients = new ArrayList<>();
    private ArrayList<Doctor> doctors = new ArrayList<>();
    private ArrayList<Appointment> appointments = new ArrayList<>();


    public void addPatient(Patient patient) throws ClinicException {
        if (patient == null) {
            throw new ClinicException("Patient cannot be empty.");
        }
        if (findPatientById(patient.getId()) != null) {
            throw new ClinicException("A patient with that ID already exists.");
        }
        patients.add(patient);
    }

    public void addDoctor(Doctor doctor) throws ClinicException {
        if (doctor == null) {
            throw new ClinicException("Doctor cannot be empty.");
        }
        if (findDoctorById(doctor.getId()) != null) {
            throw new ClinicException("A doctor with that ID already exists.");
        }
        doctors.add(doctor);
    }

    public Patient findPatientById(String id) {
        for (Patient p : patients) {
            if (p.getId().equalsIgnoreCase(id)) {
                return p;
            }
        }
        return null;
    }

    public Doctor findDoctorById(String id) {
        for (Doctor d : doctors) {
            if (d.getId().equalsIgnoreCase(id)) {
                return d;
            }
        }
        return null;
    }

    public List<Patient> searchPatientsByName(String text) {
        ArrayList<Patient> result = new ArrayList<>();
        String search = text == null ? "" : text.trim().toLowerCase();
        for (Patient p : patients) {
            if (p.getName().toLowerCase().contains(search)) {
                result.add(p);
            }
        }
        return result;
    }

    public List<Patient> getPatients() {
        return Collections.unmodifiableList(patients);
    }

    public List<Doctor> getDoctors() {
        return Collections.unmodifiableList(doctors);
    }

    public List<Appointment> getAppointments() {
        return Collections.unmodifiableList(appointments);
    }

    public Appointment bookAppointment(Patient patient, Doctor doctor,
            LocalDate date, LocalTime time, String type) throws ClinicException {

        if (patient == null) {
            throw new ClinicException("Please select a patient.");
        }
        if (doctor == null) {
            throw new ClinicException("Please select a doctor.");
        }
        checkDateAndTime(date, time);
        if (isDoctorBusy(doctor, date, time, null)) {
            throw new ClinicException("That doctor is already booked at that time.");
        }

        String id = nextAppointmentId();
        Appointment appointment;
        if ("Consultation".equals(type)) {
            appointment = new ConsultationAppointment(id, patient, doctor, date, time);
        } else if ("Follow-up".equals(type)) {
            appointment = new FollowUpAppointment(id, patient, doctor, date, time);
        } else {
            throw new ClinicException("Please choose Consultation or Follow-up.");
        }
        appointments.add(appointment);
        return appointment;
    }

    public void rescheduleAppointment(Appointment appointment,
            LocalDate newDate, LocalTime newTime) throws ClinicException {
        if (appointment == null) {
            throw new ClinicException("Please select an appointment.");
        }
        checkDateAndTime(newDate, newTime);

        if (isDoctorBusy(appointment.getDoctor(), newDate, newTime, appointment)) {
            throw new ClinicException("That doctor is already booked at that time.");
        }
        appointment.reschedule(newDate, newTime);
    }

    public void cancelAppointment(Appointment appointment) throws ClinicException {
        if (appointment == null) {
            throw new ClinicException("Please select an appointment.");
        }
        appointment.cancel();
    }

    public void completeAppointment(Appointment appointment) throws ClinicException {
        if (appointment == null) {
            throw new ClinicException("Please select an appointment.");
        }
        appointment.complete();
    }

    public List<Appointment> filterAppointments(Doctor doctor, LocalDate date, String status) {
        ArrayList<Appointment> result = new ArrayList<>();
        for (Appointment a : appointments) {
            boolean doctorOk = doctor == null
                    || a.getDoctor().getId().equals(doctor.getId());
            boolean dateOk = date == null || a.getDate().equals(date);
            boolean statusOk = status == null || a.getStatus().equals(status);
            if (doctorOk && dateOk && statusOk) {
                result.add(a);
            }
        }
        return result;
    }

    private void checkDateAndTime(LocalDate date, LocalTime time) throws ClinicException {
        if (date == null) {
            throw new ClinicException("Please enter a date.");
        }
        if (time == null) {
            throw new ClinicException("Please select a time.");
        }
        if (date.isBefore(LocalDate.now())) {
            throw new ClinicException("The date cannot be in the past.");
        }
    }

    private boolean isDoctorBusy(Doctor doctor, LocalDate date, LocalTime time,
            Appointment ignore) {
        for (Appointment a : appointments) {
            if (a != ignore
                    && a.isActive()
                    && a.getDoctor().getId().equals(doctor.getId())
                    && a.getDate().equals(date)
                    && a.getTime().equals(time)) {
                return true;
            }
        }
        return false;
    }

    private String nextAppointmentId() {
        int number = appointments.size() + 1;
        while (true) {
            String id = String.format("A%03d", number);
            boolean used = false;
            for (Appointment a : appointments) {
                if (a.getId().equals(id)) {
                    used = true;
                    break;
                }
            }
            if (!used) {
                return id;
            }
            number++;
        }
    }
}