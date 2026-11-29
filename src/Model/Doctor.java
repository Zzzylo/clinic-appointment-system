package Model;

public class Doctor extends Person {
    private String specialization;
    private double consultationRate;

    public Doctor(String id, String name, String contactNumber,
                  String specialization, double consultationRate) throws ClinicException {
        super(id, name, contactNumber);
        setSpecialization(specialization);
        setConsultationRate(consultationRate);
    }

    public String getSpecialization() { return specialization; }
    public double getConsultationRate() { return consultationRate; }

    public void setSpecialization(String specialization) throws ClinicException {
        if (specialization == null || specialization.trim().isEmpty()) {
            throw new ClinicException("Specialization cannot be blank.");
        }
        this.specialization = specialization.trim();
    }

    public void setConsultationRate(double consultationRate) throws ClinicException {
        if (consultationRate < 0) {
            throw new ClinicException("Consultation rate cannot be negative.");
        }
        this.consultationRate = consultationRate;
    }

    @Override
    public String getRole() { return "Doctor"; }
}
