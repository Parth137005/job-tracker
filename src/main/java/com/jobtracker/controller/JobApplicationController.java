package com.jobtracker.controller;

import com.jobtracker.entity.JobApplication;
import com.jobtracker.entity.JobApplication.ApplicationStatus;
import com.jobtracker.repository.UserRepository;
import com.jobtracker.service.JobApplicationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/jobs")
@RequiredArgsConstructor
@Tag(name = "Job Applications")
@SecurityRequirement(name = "bearerAuth")
public class JobApplicationController {

    private final JobApplicationService jobService;
    private final UserRepository userRepo;

    private String getUserId(UserDetails userDetails) {
        return userRepo.findByEmail(userDetails.getUsername())
                .orElseThrow().getId();
    }

    @PostMapping
    @Operation(summary = "Create a new job application")
    public ResponseEntity<JobApplication> create(
            @AuthenticationPrincipal UserDetails userDetails,
            @Valid @RequestBody CreateJobRequest req) {
        String userId = getUserId(userDetails);
        return ResponseEntity.ok(jobService.create(
                userId, req.companyName, req.jobTitle, req.jobDescription,
                req.jobUrl, req.location, req.salaryRange, req.status,
                req.appliedDate, req.followUpDate, req.notes));
    }

    @GetMapping
    @Operation(summary = "Get all applications, optionally filter by status")
    public ResponseEntity<List<JobApplication>> getAll(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam(required = false) ApplicationStatus status) {
        return ResponseEntity.ok(jobService.getAll(getUserId(userDetails), status));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a single application by ID")
    public ResponseEntity<JobApplication> getById(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable String id) {
        return ResponseEntity.ok(jobService.getById(id, getUserId(userDetails)));
    }

    @PatchMapping("/{id}")
    @Operation(summary = "Update fields of an application")
    public ResponseEntity<JobApplication> update(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable String id,
            @RequestBody Map<String, Object> fields) {
        return ResponseEntity.ok(jobService.update(id, getUserId(userDetails), fields));
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Update application status")
    public ResponseEntity<JobApplication> updateStatus(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable String id,
            @RequestBody Map<String, String> body) {
        ApplicationStatus status = ApplicationStatus.valueOf(body.get("status"));
        return ResponseEntity.ok(jobService.updateStatus(id, getUserId(userDetails), status));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete an application")
    public ResponseEntity<Void> delete(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable String id) {
        jobService.delete(id, getUserId(userDetails));
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/dashboard")
    @Operation(summary = "Get dashboard stats")
    public ResponseEntity<Map<String, Object>> dashboard(
            @AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(jobService.getDashboardStats(getUserId(userDetails)));
    }

    @PostMapping("/{id}/analyze")
    @Operation(summary = "Trigger async AI resume analysis")
    public ResponseEntity<Map<String, String>> analyze(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable String id,
            @Valid @RequestBody AnalyzeRequest req) {
        jobService.triggerAnalysis(id, getUserId(userDetails), req.resumeText);
        return ResponseEntity.accepted().body(
                Map.of("message", "Analysis started. Results will be saved shortly."));
    }

    @Getter @Setter
    static class CreateJobRequest {
        @NotBlank String companyName;
        @NotBlank String jobTitle;
        String jobDescription;
        String jobUrl;
        String location;
        String salaryRange;
        ApplicationStatus status;
        LocalDate appliedDate;
        LocalDate followUpDate;
        String notes;
    }

    @Getter @Setter
    static class AnalyzeRequest {
        @NotNull Long jobApplicationId;
        @NotBlank String resumeText;
    }
}
