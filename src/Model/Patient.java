package Model;

public class Patient extends Person {
    private int age;
    private String notes;

    public Patient(String id, String name, String contactNumber, int age, String notes)
            throws ClinicException {
        super(id, name, contactNumber);
        setAge(age);
        this.notes = notes;
    }

    public int getAge() { return age; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }

    public void setAge(int age) throws ClinicException {
        if (age <= 0 || age > 120) {
            throw new ClinicException("Please enter a valid age.");
        }
        this.age = age;
    }

    @Override
    public String getRole() { return "Patient"; }
}
