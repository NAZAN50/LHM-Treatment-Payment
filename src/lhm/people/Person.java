package lhm.people;

public abstract class Person {

    private String personId;
    private String name;
    private String email;
    private String phone;

    protected Person(String personId, String name, String email, String phone) {
        this.personId = personId;
        this.name = name;
        this.email = email;
        this.phone = phone;
    }

    public String getContactDetails() {
        return name + " <" + email + ">, " + phone;
    }

    public String getPersonId() { return personId; }
    public String getName() { return name; }
}
