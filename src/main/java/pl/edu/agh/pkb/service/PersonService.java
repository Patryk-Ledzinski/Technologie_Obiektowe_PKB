package pl.edu.agh.pkb.service;

import org.springframework.stereotype.Service;
import pl.edu.agh.pkb.model.person.Person;
import pl.edu.agh.pkb.repository.PersonRepository;

import java.util.List;

@Service
public class PersonService {
    private final PersonRepository personRepository;

    public PersonService(PersonRepository personRepository) {
        this.personRepository = personRepository;
    }

    public Person getById(Long id) {
        var result = personRepository.findById(id);
        return result.orElseThrow();
    }

    public List<Person> getAll() {
        return personRepository.findAll();
    }

    public Person create(Person person) {
        if (person.getId() != null) {
            throw new IllegalArgumentException("A new person must not have an ID");
        }

        return personRepository.save(person);
    }

    public Person updateLastName(Long id, String lastName) {
        Person person = getById(id);
        person.setLastName(lastName);
        return personRepository.save(person);
    }

    public Person updateFirstName(Long id, String firstName) {
        Person person = getById(id);
        person.setFirstName(firstName);
        return personRepository.save(person);
    }

    public void delete(Long id) {
        Person person = getById(id);
        personRepository.delete(person);
    }
}
