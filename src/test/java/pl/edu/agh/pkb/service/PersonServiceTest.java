package pl.edu.agh.pkb.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pl.edu.agh.pkb.model.common.BaseEntity;
import pl.edu.agh.pkb.model.person.Person;
import pl.edu.agh.pkb.repository.PersonRepository;

import java.lang.reflect.Field;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PersonServiceTest {

    @Mock
    private PersonRepository personRepository;

    @InjectMocks
    private PersonService personService;

    private static void setId(BaseEntity entity, Long id) {
        try {
            Field idField = BaseEntity.class.getDeclaredField("id");
            idField.setAccessible(true);
            idField.set(entity, id);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Cannot set id", e);
        }
    }

    @Test
    void createShouldSaveWhenIdIsNullAndThrowWhenIdPresent() {
        Person validPerson = new Person("Jan", "Kowalski", "DOC1");
        when(personRepository.save(validPerson)).thenReturn(validPerson);

        assertEquals(validPerson, personService.create(validPerson));
        verify(personRepository).save(validPerson);

        Person personWithId = new Person("Anna", "Nowak", "DOC2");
        setId(personWithId, 10L);

        assertThrows(IllegalArgumentException.class, () -> personService.create(personWithId));
        verify(personRepository, never()).save(personWithId);
    }

    @Test
    void getByIdUpdateNamesGetAllAndDeleteShouldWork() {
        Person person = new Person("Jan", "Kowalski", "DOC1");
        when(personRepository.findById(3L)).thenReturn(Optional.of(person));
        when(personRepository.findById(404L)).thenReturn(Optional.empty());
        when(personRepository.findAll()).thenReturn(List.of(person));
        when(personRepository.save(person)).thenReturn(person);

        assertEquals(person, personService.getById(3L));
        assertThrows(NoSuchElementException.class, () -> personService.getById(404L));

        assertEquals("Janusz", personService.updateFirstName(3L, "Janusz").getFirstName());
        assertEquals("Nowak", personService.updateLastName(3L, "Nowak").getLastName());
        assertEquals(1, personService.getAll().size());

        personService.delete(3L);
        verify(personRepository).delete(person);
    }
}