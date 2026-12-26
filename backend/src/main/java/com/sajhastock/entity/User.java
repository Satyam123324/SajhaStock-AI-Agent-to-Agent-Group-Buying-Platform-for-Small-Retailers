package com.sajhastock.entity;

import com.sajhastock.enums.Role;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Authentication principal. A user has exactly one role. A SHOP_OWNER links to a Shop,
 * a WHOLESALER links to a Wholesaler; ADMIN and DELIVERY_PARTNER have neither.
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "users", uniqueConstraints = @UniqueConstraint(columnNames = "email"))
public class User extends BaseEntity {

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false)
    private String passwordHash;

    @Column(nullable = false)
    private String fullName;

    private String phone;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Role role;

    /** true for accounts created via OAuth2 (Google) where no local password exists. */
    private boolean oauthUser = false;

    @Column(unique = true)
    private String googleSubject;

    private boolean enabled = true;

    public User(String email, String passwordHash, String fullName, Role role) {
        this.email = email;
        this.passwordHash = passwordHash;
        this.fullName = fullName;
        this.role = role;
    }
}
