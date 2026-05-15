package com.jobtracker.repository;

import com.jobtracker.entity.JobApplication;
import com.jobtracker.entity.JobApplication.ApplicationStatus;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface JobApplicationRepository extends MongoRepository<JobApplication, String> {

    List<JobApplication> findByUserId(String userId);

    List<JobApplication> findByUserIdAndStatus(String userId, ApplicationStatus status);

    Optional<JobApplication> findByIdAndUserId(String id, String userId);

    @Query("{ 'followUpDate': ?0, 'reminderSent': false }")
    List<JobApplication> findApplicationsDueForReminder(LocalDate date);

    long countByUserId(String userId);

    long countByUserIdAndStatus(String userId, ApplicationStatus status);
}
