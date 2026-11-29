package Model;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Scanner;

public class Main {

    static LocalDate readDate(Scanner sc) {
        System.out.print("Date (example 12/1 or 12/1/2026): ");
        String[] p = sc.nextLine().trim().split("[/\\-\\s]+");
        if (p.length == 2) {
            return LocalDate.of(LocalDate.now().getYear(),
                    Integer.parseInt(p[0]), Integer.parseInt(p[1]));
        }
        if (p.length != 3) {
            throw new DateTimeException("Wrong date format.");
        }
        int a = Integer.parseInt(p[0]);
        int b = Integer.parseInt(p[1]);
        int c = Integer.parseInt(p[2]);
        if (p[0].length() == 4) {
            return LocalDate.of(a, b, c);
        }
        return LocalDate.of(c, a, b);     
    }

    static LocalTime readTime(Scanner sc) {
        System.out.print("Time (example 9:30am or 14:00): ");
        String s = sc.nextLine().trim().toLowerCase().replace(" ", "");
        boolean pm = s.endsWith("pm");
        boolean am = s.endsWith("am");
        if (pm || am) {
            s = s.substring(0, s.length() - 2);
        }
        int hour;
        int minute = 0;
        if (s.contains(":") || s.contains(".")) {
            String[] t = s.split("[:.]");
            hour = Integer.parseInt(t[0]);
            minute = Integer.parseInt(t[1]);
        } else if (s.length() <= 2) {
            hour = Integer.parseInt(s);          
        } else {
            hour = Integer.parseInt(s.substring(0, s.length() - 2)); 
            minute = Integer.parseInt(s.substring(s.length() - 2));
        }
        if (pm && hour < 12) {
            hour += 12;
        }
        if (am && hour == 12) {
            hour = 0;
        }
        return LocalTime.of(hour, minute);
    }

    static boolean isDoctorBusy(ArrayList<Appointment> list, Doctor doctor,
                                LocalDate date, LocalTime time, Appointment ignore) {
        for (Appointment a : list) {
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

    static LocalDateTime askFreeSlot(Scanner sc, ArrayList<Appointment> list,
                                     Doctor doctor, Appointment ignore) {
        while (true) {
            try {
                LocalDate date = readDate(sc);
                LocalTime time = readTime(sc);
                if (isDoctorBusy(list, doctor, date, time, ignore)) {
                    System.out.println(doctor.getName() + " is not available at that date and time."
                            + " Please choose another.");
                    continue; 
                }
                return LocalDateTime.of(date, time);
            } catch (DateTimeException | NumberFormatException | ArrayIndexOutOfBoundsException e) {
                System.out.println("Invalid date or time. Try 12/1 for the date and 9:30am for the time.");
            }
        }
    }

    static boolean askYesNo(Scanner sc, String question) {
        while (true) {
            System.out.print(question);
            String answer = sc.nextLine().trim().toLowerCase();
            if (answer.startsWith("y")) {
                return true;
            }
            if (answer.startsWith("n")) {
                return false;
            }
            System.out.println("Please type y or n.");
        }
    }

    static boolean askIsConsultation(Scanner sc) {
        while (true) {
            System.out.print("Type (1 = Consultation, 2 = Follow-up): ");
            String answer = sc.nextLine().trim();
            if (answer.equals("1")) {
                return true;
            }
            if (answer.equals("2")) {
                return false;
            }
            System.out.println("Please type 1 or 2.");
        }
    }

    static Patient readPatient(Scanner sc) throws ClinicException {
        System.out.println("--- Patient details ---");
        System.out.print("Patient ID: ");
        String pid = sc.nextLine();
        System.out.print("Name: ");
        String pname = sc.nextLine();
        System.out.print("Contact number: ");
        String pcontact = sc.nextLine();
        System.out.print("Age: ");
        int age = Integer.parseInt(sc.nextLine().trim());
        System.out.print("Notes: ");
        String notes = sc.nextLine();
        return new Patient(pid, pname, pcontact, age, notes);
    }

    static Doctor readDoctor(Scanner sc) throws ClinicException {
        System.out.println("--- Doctor details ---");
        System.out.print("Doctor ID: ");
        String did = sc.nextLine();
        System.out.print("Name: ");
        String dname = sc.nextLine();
        System.out.print("Contact number: ");
        String dcontact = sc.nextLine();
        System.out.print("Specialization: ");
        String spec = sc.nextLine();
        System.out.print("Consultation rate: ");
        double rate = Double.parseDouble(sc.nextLine().trim());
        return new Doctor(did, dname, dcontact, spec, rate);
    }

    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        try {
            Patient patient = readPatient(sc);
            Doctor doctor = readDoctor(sc);

            ArrayList<Appointment> appointments = new ArrayList<>();

            boolean another = true;
            while (another) {

                System.out.println("--- New appointment ---");
                boolean consultation = askIsConsultation(sc);
                LocalDateTime slot = askFreeSlot(sc, appointments, doctor, null);
                String id = String.format("A%03d", appointments.size() + 1);

                Appointment a;
                if (consultation) {
                    a = new ConsultationAppointment(id, patient, doctor,
                            slot.toLocalDate(), slot.toLocalTime());
                } else {
                    a = new FollowUpAppointment(id, patient, doctor,
                            slot.toLocalDate(), slot.toLocalTime());
                }
                appointments.add(a);
                System.out.println("Booked! " + a.getSummary() + " - Fee: " + a.computeFee());

                if (askYesNo(sc, "Reschedule it? (y/n): ")) {
                    LocalDateTime newSlot = askFreeSlot(sc, appointments, doctor, a);
                    a.reschedule(newSlot.toLocalDate(), newSlot.toLocalTime());
                    System.out.println("Rescheduled: " + a.toFileLine());
                }

                if (askYesNo(sc, "Cancel it? (y/n): ")) {
                    a.cancel();
                    System.out.println("Status: " + a.getStatus());
                    try {
                        a.cancel(); 
                    } catch (ClinicException e) {
                        System.out.println("Expected error: " + e.getMessage());
                    }
                }

                System.out.println("--- All appointments so far ---");
                for (Appointment x : appointments) {
                    System.out.println(x.toFileLine());
                }

                another = askYesNo(sc, "Make another appointment? (y/n): ");
                if (another && !askYesNo(sc, "Same patient and doctor? (y/n): ")) {
                    patient = readPatient(sc);
                    doctor = readDoctor(sc);
                }
            }

            try {
                new Patient("P999", "Bad Age", "0917", 0, "");
            } catch (ClinicException e) {
                System.out.println("Expected error: " + e.getMessage());
            }
            System.out.println("Goodbye!");
        } catch (ClinicException e) {
            System.out.println("Error: " + e.getMessage());
        } catch (NumberFormatException e) {
            System.out.println("Error: please enter numbers only (no letters).");
        }
    }
}
