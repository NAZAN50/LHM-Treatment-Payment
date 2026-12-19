package lhm.people;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import lhm.insurance.InsurancePolicy;
import lhm.treatment.TreatmentCourse;

public class Client extends Person {

    private LocalDate dateOfBirth;
    private String address;
    private List<InsurancePolicy> policies = new ArrayList<>();
    private List<TreatmentCourse> courses = new ArrayList<>();

    public Client(String personId, String name, String email, String phone, LocalDate dateOfBirth, String address) {
        super(personId, name, email, phone);
        this.dateOfBirth = dateOfBirth;
        this.address = address;
    }

    public void addPolicy(InsurancePolicy policy) {
        policies.add(policy);
    }

    public void addCourse(TreatmentCourse course) {
        courses.add(course);
    }

    public List<InsurancePolicy> getPolicies() { return policies; }
    public List<TreatmentCourse> getTreatmentCourses() { return courses; }
    public LocalDate getDateOfBirth() { return dateOfBirth; }
    public String getAddress() { return address; }
}
