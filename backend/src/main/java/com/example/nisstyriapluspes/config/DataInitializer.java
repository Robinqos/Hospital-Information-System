package com.example.nisstyriapluspes.config;

import com.example.nisstyriapluspes.entity.AppUser;
import com.example.nisstyriapluspes.entity.Person;
import com.example.nisstyriapluspes.entity.Role;
import com.example.nisstyriapluspes.repository.AppUserRepository;
import com.example.nisstyriapluspes.repository.PersonRepository;
import com.example.nisstyriapluspes.repository.RoleRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@ConditionalOnProperty(
        name = "app.seed.enabled",
        havingValue = "true"
)
public class DataInitializer implements CommandLineRunner {

    private final PersonRepository personRepository;
    private final RoleRepository roleRepository;
    private final AppUserRepository appUserRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(
            PersonRepository personRepository,
            RoleRepository roleRepository,
            AppUserRepository appUserRepository,
            PasswordEncoder passwordEncoder) {

        this.personRepository = personRepository;
        this.roleRepository = roleRepository;
        this.appUserRepository = appUserRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {

        createUser("admin", "Admin123!",
                "Test", "Admin", "ADMIN");

        createUser("doctor", "Doctor123!",
                "Test", "Doctor", "DOCTOR");

        createUser("nurse", "Nurse123!",
                "Test", "Nurse", "NURSE");

        createUser("receptionist", "Receptionist123!",
                "Test", "Receptionist", "RECEPTIONIST");

        createUser("patient", "Patient123!",
                "Test", "Patient", "PATIENT");

        createUser("pharmacist", "Pharmacist123!",
                "Test", "Pharmacist", "PHARMACIST");
    }

    private void createUser(
            String username,
            String password,
            String firstName,
            String lastName,
            String roleName) {

        if (appUserRepository.existsByUsername(username)) {
            return;
        }

        Role role = roleRepository.findByName(roleName)
                .orElseThrow(() ->
                        new IllegalStateException(
                                "Role not found: " + roleName));

        Person person = new Person();
        person.setFirstName(firstName);
        person.setLastName(lastName);

        personRepository.save(person);

        AppUser appUser = new AppUser();
        appUser.setPerson(person);
        appUser.setRole(role);
        appUser.setUsername(username);
        appUser.setPasswordHash(passwordEncoder.encode(password));
        appUser.setEnabled(true);

        appUserRepository.save(appUser);
    }
}