package com.saudi.company.model;

import jakarta.persistence.*;

import java.util.UUID;

@Entity
@Table(name = "files")
public class FileUpload {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    private String userId;   // who uploaded
    private String filename;
    private String contentType;

    @Lob
    private byte[] data;     // OR save a path in storage service

    @ManyToOne
    @JoinColumn(name = "company_id", nullable = false)
    private Company company;
}

