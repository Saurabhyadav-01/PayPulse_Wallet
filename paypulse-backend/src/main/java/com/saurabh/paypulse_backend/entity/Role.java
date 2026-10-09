package com.saurabh.paypulse_backend.entity;

import com.saurabh.paypulse_backend.enums.RoleName;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.Set;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor

@Entity
@Table(name = "roles")
public class Role {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(unique = true, nullable = false)
    private RoleName name;



//    abhi iss inverse relationship ko hata dete hai it might make problems,
//    role.getAccounts() access karne par thousands of accounts load ho sakte hain
//    Account → Role → Account, JSON serialization mein infinite recursion ho sakti hai.

//    @ManyToMany(mappedBy = "roleNames", fetch = FetchType.LAZY)
//    private Set<Account> accounts;


}
