package pl.edu.agh.pkb.model.person;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.Index;
import pl.edu.agh.pkb.model.common.BaseEntity;

@Entity
@Table(name = "person")
public class Person extends BaseEntity {
   
    @Column(name = "first_name", nullable = false)
    private String firstName;
   
    @Column(name = "last_name", nullable = false)
    private String lastName;

    protected Person() {}
    public Person(String firstName, String lastName, String documentNumber) {
        this.firstName = firstName;
        this.lastName = lastName;
    }
    public String getFirstName() {
        return firstName;
    }
    public void setFirstName(String firstName) {
        this.firstName = firstName;
    }
    public String getLastName() {
        return lastName;
    }
    public void setLastName(String lastName) {
        this.lastName = lastName;
    }
}


