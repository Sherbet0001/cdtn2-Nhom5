package com.marketplace.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Lob;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "tbl_application_cvs")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ApplicationCv {

    public static final int MAX_BYTES = 5 * 1024 * 1024;
    public static final int MAX_FILENAME_LENGTH = 255;

    @Id
    @Column(name = "application_id")
    private Long applicationId;

    @MapsId
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "application_id")
    private JobApplication application;

    @Column(name = "file_name", nullable = false, length = MAX_FILENAME_LENGTH)
    private String fileName;

    @Lob
    @Column(name = "pdf_data", nullable = false, length = MAX_BYTES)
    private byte[] pdfData;

    public ApplicationCv(JobApplication application, String fileName, byte[] pdfData) {
        this.application = application;
        this.fileName = fileName;
        this.pdfData = pdfData;
    }
}
