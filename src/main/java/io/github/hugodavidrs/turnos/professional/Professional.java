package io.github.hugodavidrs.turnos.professional;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import io.github.hugodavidrs.turnos.user.User;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "professionals")
public class Professional {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Cuenta con la que el profesional inicia sesión; puede no tener (alta solo administrativa). */
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", unique = true)
    private User user;

    @Column(name = "full_name", nullable = false, length = 120)
    private String fullName;

    @Column(nullable = false, length = 80)
    private String specialty;

    @Column(name = "slot_minutes", nullable = false)
    private short slotMinutes;

    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @OneToMany(mappedBy = "professional", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<WorkingHours> workingHours = new ArrayList<>();

    protected Professional() {
        // JPA
    }

    public Professional(String fullName, String specialty, int slotMinutes, User user) {
        this.fullName = fullName.trim();
        this.specialty = specialty.trim();
        this.slotMinutes = (short) slotMinutes;
        this.user = user;
        this.createdAt = Instant.now();
    }

    /** Reemplaza el horario semanal completo (la base de datos rechaza bloques empalmados). */
    public void replaceWorkingHours(List<WorkingHours> blocks) {
        workingHours.clear();
        blocks.forEach(b -> {
            b.assignTo(this);
            workingHours.add(b);
        });
    }

    public List<WorkingHours> hoursOn(DayOfWeek day) {
        return workingHours.stream()
                .filter(h -> h.getDayOfWeek() == day)
                .sorted(Comparator.comparing(WorkingHours::getStartTime))
                .toList();
    }

    public Long getId() {
        return id;
    }

    public User getUser() {
        return user;
    }

    public String getFullName() {
        return fullName;
    }

    public String getSpecialty() {
        return specialty;
    }

    public Duration getSlotDuration() {
        return Duration.ofMinutes(slotMinutes);
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public List<WorkingHours> getWorkingHours() {
        return workingHours.stream()
                .sorted(Comparator.comparing(WorkingHours::getDayOfWeek)
                        .thenComparing(WorkingHours::getStartTime))
                .toList();
    }
}
