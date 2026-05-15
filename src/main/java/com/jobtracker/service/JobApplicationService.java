package com.jobtracker.service;

import com.jobtracker.entity.JobApplication;
import com.jobtracker.entity.JobApplication.ApplicationStatus;
import com.jobtracker.entity.User;
import com.jobtracker.repository.JobApplicationRepository;
import com.jobtracker.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.*;

@Service
@RequiredArgsConstructor
public class JobApplicationService {

    private final JobApplicationRepository jobRepo;
    private final UserRepository userRepo;
    private final AiAnalysisService aiAnalysisService;

    public JobApplication create(String userId, String companyName, String jobTitle,
                                  String jobDescription, String jobUrl, String location,
                                  String salaryRange, ApplicationStatus status,
                                  LocalDate appliedDate, LocalDate followUpDate, String notes) {

        User user = userRepo.findById(userId)
                .orElseThrow(() -> new NoSuchElementException("User not found"));

        var job = JobApplication.builder()
                .companyName(companyName).jobTitle(jobTitle)
                .jobDescription(jobDescription).jobUrl(jobUrl)
                .location(location).salaryRange(salaryRange)
                .status(status != null ? status : ApplicationStatus.APPLIED)
                .appliedDate(appliedDate != null ? appliedDate : LocalDate.now())
                .followUpDate(followUpDate).notes(notes)
                .user(user).build();

        return jobRepo.save(job);
    }

    public List<JobApplication> getAll(String userId, ApplicationStatus filter) {
        return filter != null
                ? jobRepo.findByUserIdAndStatus(userId, filter)
                : jobRepo.findByUserId(userId);
    }

    public JobApplication getById(String id, String userId) {
        return jobRepo.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new NoSuchElementException("Application not found"));
    }

    public JobApplication updateStatus(String id, String userId, ApplicationStatus status) {
        var job = getById(id, userId);
        job.setStatus(status);
        return jobRepo.save(job);
    }

    public JobApplication update(String id, String userId, Map<String, Object> fields) {
        var job = getById(id, userId);
        fields.forEach((k, v) -> {
            switch (k) {
                case "companyName"    -> job.setCompanyName((String) v);
                case "jobTitle"       -> job.setJobTitle((String) v);
                case "jobDescription" -> job.setJobDescription((String) v);
                case "jobUrl"         -> job.setJobUrl((String) v);
                case "location"       -> job.setLocation((String) v);
                case "salaryRange"    -> job.setSalaryRange((String) v);
                case "status"         -> job.setStatus(ApplicationStatus.valueOf((String) v));
                case "notes"          -> job.setNotes((String) v);
                case "followUpDate"   -> job.setFollowUpDate(LocalDate.parse((String) v));
                case "interviewDate"  -> job.setInterviewDate(LocalDate.parse((String) v));
            }
        });
        return jobRepo.save(job);
    }

    public void delete(String id, String userId) {
        jobRepo.delete(getById(id, userId));
    }

    public Map<String, Object> getDashboardStats(String userId) {
        long total = jobRepo.countByUserId(userId);
        Map<String, Long> byStatus = new LinkedHashMap<>();

        long interviews = 0, offers = 0;
        for (ApplicationStatus s : ApplicationStatus.values()) {
            long count = jobRepo.countByUserIdAndStatus(userId, s);
            if (count > 0) byStatus.put(s.name(), count);
            if (s.name().contains("ROUND") || s.name().equals("PHONE_SCREEN")) interviews += count;
            if (s.name().equals("OFFER_RECEIVED") || s.name().equals("ACCEPTED")) offers += count;
        }

        List<JobApplication> recent = jobRepo.findByUserId(userId).stream()
                .sorted(Comparator.comparing(JobApplication::getCreatedAt,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .limit(5).toList();

        return Map.of(
            "totalApplications", total,
            "applicationsByStatus", byStatus,
            "interviewConversionRate", total > 0 ? Math.round((double) interviews / total * 1000) / 10.0 : 0,
            "offerConversionRate",     total > 0 ? Math.round((double) offers / total * 1000) / 10.0 : 0,
            "recentApplications", recent.stream().map(JobApplication::getCompanyName).toList()
        );
    }

    public void triggerAnalysis(String jobId, String userId, String resumeText) {
        var job = getById(jobId, userId);
        if (job.getJobDescription() == null || job.getJobDescription().isBlank())
            throw new IllegalStateException("Job description required for AI analysis");
        aiAnalysisService.analyzeAsync(job, resumeText);
    }
}
