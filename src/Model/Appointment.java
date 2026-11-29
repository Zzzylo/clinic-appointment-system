package com.mycompany.main_1;

import java.time.LocalDate;
import java.time.LocalTime;

public abstract class Appointment implements Schedulable {
    public static final String BOOKED = "Booked";
    public static final String COMPLETED = "Completed";
    public static final String CANCELLED = "Cancelled";

    private String id;
    private Patient patient;
    private Doctor doctor;
    private LocalDate date;
    private LocalTime time;
    private String status; 

    public Appointment(String id, Patient patient, Doctor doctor,
                       LocalDate date, LocalTime time) throws ClinicException {
        this(id, patient, doctor, date, time, BOOKED);
    }

    public Appointment(String id, Patient patient, Doctor doctor,
                       LocalDate date, LocalTime time, String status) throws ClinicException {
        if (patient == null) throw new ClinicException("Please select a patient.");
        if (doctor == null) throw new ClinicException("Please select a doctor.");
        if (date == null) throw new ClinicException("Please enter a date.");
        if (time == null) throw new ClinicException("Please select a time.");
        if (!status.equals(BOOKED) && !status.equals(COMPLETED) && !status.equals(CANCELLED)) {
            throw new ClinicException("Invalid appointment status.");
        }
        this.id = id;
        this.patient = patient;
        this.doctor = doctor;
        this.date = date;
        this.time = time;
        this.status = status;
    }

    public String getId() { return id; }
    public Patient getPatient() { return patient; }
    public Doctor getDoctor() { return doctor; }
    public LocalDate getDate() { return date; }
    public LocalTime getTime() { return time; }
    public String getStatus() { return status; }

    public abstract double computeFee();   
    public abstract String getSummary();  
    public abstract String getType();      

    @Override
    public boolean isActive() {
        return status.equals(BOOKED);
    }

    @Override
    public void cancel() throws ClinicException {
        if (!isActive()) {
            throw new ClinicException("Only booked appointments can be cancelled.");
        }
        status = CANCELLED;
    }

    @Override
    public void reschedule(LocalDate newDate, LocalTime newTime) throws ClinicException {
        if (!isActive()) {
            throw new ClinicException("Only booked appointments can be rescheduled.");
        }
        if (newDate == null || newTime == null) {
            throw new ClinicException("Please provide a new date and time.");
        }
        this.date = newDate;
        this.time = newTime;
    }

    public void complete() throws ClinicException {
        if (!isActive()) {
            throw new ClinicException("Only booked appointments can be marked completed.");
        }
        status = COMPLETED;
    }

    public String toFileLine() {
        return id + "|" + patient.getId() + "|" + doctor.getId() + "|"
                + date + "|" + time + "|" + getType() + "|" + status;
    }
}
