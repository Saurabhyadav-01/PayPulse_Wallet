package com.saurabh.paypulse_backend.entity;

import com.saurabh.paypulse_backend.enums.AccountStatus;
import com.saurabh.paypulse_backend.enums.RoleName;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor

@Entity

public class Account {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
//    IF WE USE LONG THEN KOI BHI PERSON IK ACCOUNT KI ID JAANKAR BAAKI KE ACCOUNT
//    KI ID GUESS KAREGA, BUT UUID IS RANDOM TOH GUESS KARNA MUSKIL H AND ACCOUNT NUMBER IS
//    PUBLIC FACING DATA SO WE NEED TO PRACTICE SUCH TINY SECURITY PRECAUTIONS

    @Column(unique = true, nullable = false)
    private String email;

    @Column(nullable = false)
    private String passwordHash;

    @Column(nullable = false, length = 100)
    private String displayName;

    @Column(nullable = false)
    private boolean emailVerified = false;

    @Column(unique = true, nullable = false)
    private String handle;

    @Enumerated(EnumType.STRING)
    private AccountStatus status;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "account_roles",
            joinColumns = @JoinColumn(name = "account_id"),
            inverseJoinColumns = @JoinColumn(name = "role_id"))
    private Set<Role> roleNames = new HashSet<>();

    @CreationTimestamp
    private Instant createdAt;

    @UpdateTimestamp
    private Instant updatedAt;
}
