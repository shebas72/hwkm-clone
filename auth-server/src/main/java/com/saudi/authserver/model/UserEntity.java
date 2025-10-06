
package com.saudi.authserver.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "users")
public class UserEntity {

    @Id
    private UUID id;
    private String username;
    private String password;
    private String roles;


    private UUID createdBy;

    // Constructors
    public UserEntity() {
        this.createdBy = null;
        this.id = UUID.randomUUID();
    }

    public UserEntity(String username, String password, String roles, UUID createdBy) {
        this.createdBy = createdBy;
        this.id = UUID.randomUUID();
        this.username = username;
        this.password = password;
        this.roles = roles;
    }
    public UserEntity(UUID superuserId,String username, String password, String roles, UUID createdBy) {
        this.createdBy = createdBy;
        this.id = superuserId;
        this.username = username;
        this.password = password;
        this.roles = roles;
    }

    // Getters and setters
    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getRoles() {
        return roles;
    }

    public void setRoles(String roles) {
        this.roles = roles;
    }
    public UUID getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(UUID createdBy) {
        this.createdBy = createdBy;
    }
}