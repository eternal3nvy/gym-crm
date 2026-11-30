package com.epam.gym.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.Hibernate;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

@Entity
@Table(name = "trainee")
@Getter
@Setter
@NoArgsConstructor
public class Trainee {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private LocalDate dateOfBirth;
    private String address;

    @Valid
    @NotNull
    @OneToOne(cascade = CascadeType.ALL, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @ManyToMany
    @JoinTable(
            name = "trainee_trainer",
            joinColumns = @JoinColumn(name = "trainee_id"),
            inverseJoinColumns = @JoinColumn(name = "trainer_id")
    )
    private Set<Trainer> trainers = new HashSet<>();

    @OneToMany(mappedBy = "trainee", cascade = CascadeType.REMOVE)
    private Set<Training> trainings = new HashSet<>();

    public void addTrainer(final Trainer trainer) {
        if (trainer != null && trainers.add(trainer)) {
            trainer.getTrainees().add(this);
        }
    }

    public void removeTrainer(final Trainer trainer) {
        if (trainer != null && trainers.remove(trainer)) {
            trainer.getTrainees().remove(this);
        }
    }

    // Forward profile fields to the composed User entity for backward-compatible model access.
    public String getFirstName() {
        return user == null ? null : user.getFirstName();
    }

    public void setFirstName(final String firstName) {
        ensureUser().setFirstName(firstName);
    }

    public String getLastName() {
        return user == null ? null : user.getLastName();
    }

    public void setLastName(final String lastName) {
        ensureUser().setLastName(lastName);
    }

    public String getUsername() {
        return user == null ? null : user.getUsername();
    }

    public void setUsername(final String username) {
        ensureUser().setUsername(username);
    }

    public String getPassword() {
        return user == null ? null : user.getPassword();
    }

    public void setPassword(final String password) {
        ensureUser().setPassword(password);
    }

    public boolean isActive() {
        return user != null && user.isActive();
    }

    public void setActive(final boolean active) {
        ensureUser().setActive(active);
    }

    private User ensureUser() {
        if (user == null) {
            user = new User();
        }
        return user;
    }

    @Override
    public boolean equals(final Object other) {
        if (this == other) {
            return true;
        }
        if (other == null || Hibernate.getClass(this) != Hibernate.getClass(other)) {
            return false;
        }
        final var trainee = (Trainee) other;
        return id != null && Objects.equals(id, trainee.id);
    }

    @Override
    public int hashCode() {
        return Hibernate.getClass(this).hashCode();
    }
}
