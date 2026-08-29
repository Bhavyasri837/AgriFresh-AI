package com.agrifresh.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.HashSet;
import java.util.Set;

/**
 * A registered user: a farmer, an agricultural officer, an FPO manager, or an admin.
 *
 * NOTE (Phase 1 scope): this entity stores the columns authentication will need
 * (passwordHash, isActive) but no authentication, hashing, or login logic is
 * implemented yet — that is Phase 2. passwordHash is nullable for now.
 */
@Entity
@Table(
    name = "users",
    indexes = {
        @Index(name = "idx_users_phone_number", columnList = "phone_number", unique = true)
    }
)
@Getter
@Setter
@ToString(exclude = "passwordHash")
@EqualsAndHashCode(callSuper = true)
public class User extends BaseEntity {

    @NotBlank
    @Size(max = 150)
    @Column(name = "full_name", nullable = false, length = 150)
    private String fullName;

    /**
     * Primary login/contact identifier. Phone number is required (not email) because
     * many target farmers do not have or regularly use email.
     */
    @NotBlank
    @Size(max = 20)
    @Column(name = "phone_number", nullable = false, unique = true, length = 20)
    private String phoneNumber;

    @Email
    @Size(max = 150)
    @Column(name = "email", length = 150)
    private String email;

    /** Nullable in Phase 1. Populated once authentication (Phase 2) is implemented. */
    @Size(max = 255)
    @Column(name = "password_hash", length = 255)
    private String passwordHash;

    /** BCP-47-style language tag, e.g. "en", "te", "hi". Drives i18next content on the frontend. */
    @NotBlank
    @Size(max = 10)
    @Column(name = "preferred_language", nullable = false, length = 10)
    private String preferredLanguage = "en";

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    @ManyToMany(fetch = FetchType.EAGER, cascade = {CascadeType.PERSIST, CascadeType.MERGE})
    @JoinTable(
        name = "user_roles",
        joinColumns = @JoinColumn(name = "user_id"),
        inverseJoinColumns = @JoinColumn(name = "role_id")
    )
    private Set<Role> roles = new HashSet<>();

    /**
     * Explicit setter (instead of relying on Lombok's generated one) that defensively
     * copies the incoming collection into a mutable HashSet.
     *
     * Why this is required: callers such as AuthServiceImpl#register assign roles with
     * an immutable collection literal, e.g. {@code user.setRoles(Set.of(farmerRole))}.
     * Lombok's default @Setter simply does {@code this.roles = roles;}, so the entity's
     * roles field would end up backed by that immutable Set. That works fine as long as
     * the entity stays transient/managed within the same persistence context, but as
     * soon as the entity is detached and later merged (e.g. re-fetch -> mutate ->
     * repository.save()), Hibernate's merge logic needs to clear() and repopulate the
     * persistent collection wrapping this field - clear() on an immutable Set throws
     * UnsupportedOperationException. Defensively copying here guarantees User.roles is
     * always backed by a genuinely mutable HashSet, regardless of what callers pass in.
     */
    public void setRoles(Set<Role> roles) {
        this.roles = roles == null ? new HashSet<>() : new HashSet<>(roles);
    }
}
