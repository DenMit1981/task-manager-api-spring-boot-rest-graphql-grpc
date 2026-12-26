package com.example.tasks.entity;

import com.example.tasks.enums.Role;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import static com.example.tasks.util.Constants.Entity.*;

@Entity
@Table(name = USERS_TABLE)
@NoArgsConstructor
@Getter
@Setter
@ToString(exclude = "password")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(nullable = false, updatable = false)
    private Long id;

    @Column(nullable = false, length = USER_NAME_LENGTH)
    private String name;

    @Column(nullable = false)
    private String password;

    @Column(nullable = false, length = USER_EMAIL_LENGTH)
    private String email;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = USER_ROLE_LENGTH)
    private Role role;
}
