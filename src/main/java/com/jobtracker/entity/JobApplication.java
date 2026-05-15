package com.jobtracker.entity;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.DBRef;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Document(collection = "job_applications")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class JobApplication {

    @Id
    private String id;

    private String companyName;
    private String jobTitle;
    private String jobDescription;
    private String jobUrl;
    private String location;
    private String salaryRange;

    @Builder.Default
    private ApplicationStatus status = ApplicationStatus.APPLIED;

    private LocalDate appliedDate;
    private LocalDate followUpDate;
    private LocalDate interviewDate;
    private String notes;

    private Integer matchScore;
    private String matchFeedback;
    private boolean reminderSent;

    @DBRef
    private User user;

    @CreatedDate
    private LocalDateTime createdAt;

    @LastModifiedDate
    private LocalDateTime updatedAt;

    public enum ApplicationStatus {
        APPLIED, PHONE_SCREEN, TECHNICAL_ROUND, HR_ROUND,
        OFFER_RECEIVED, ACCEPTED, REJECTED, WITHDRAWN
    }
}
