package com.epam.gym.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.Hibernate;

import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

@Entity
@Table(name = "trainer")
@Getter
@Setter
@NoArgsConstructor
public class Trainer {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Valid
    @NotNull
    @OneToOne(cascade = CascadeType.ALL, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "specialization_id", nullable = false)
    private TrainingType specialization;

    @ManyToMany(mappedBy = "trainers")
    private Set<Trainee> trainees = new HashSet<>();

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

    public void addTrainee(final Trainee trainee) {
        if (trainee != null && trainees.add(trainee)) {
            trainee.getTrainers().add(this);
        }
    }

    public void removeTrainee(final Trainee trainee) {
        if (trainee != null && trainees.remove(trainee)) {
            trainee.getTrainers().remove(this);
        }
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
        final var trainer = (Trainer) other;
        return id != null && Objects.equals(id, trainer.id);
    }

    @Override
    public int hashCode() {
        return Hibernate.getClass(this).hashCode();
    }
}
