package com.jobtracker.scheduler;

import com.jobtracker.entity.JobApplication;
import com.jobtracker.repository.JobApplicationRepository;
import com.jobtracker.service.EmailService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class ReminderScheduler {

    private final JobApplicationRepository jobRepo;
    private final EmailService emailService;

    // Runs every day at 9:00 AM
    @Scheduled(cron = "0 0 9 * * *")
    public void sendFollowUpReminders() {
        LocalDate today = LocalDate.now();
        List<JobApplication> due = jobRepo.findApplicationsDueForReminder(today);
        log.info("Reminder scheduler: {} application(s) due today", due.size());

        for (JobApplication job : due) {
            emailService.sendFollowUpReminder(job);
            job.setReminderSent(true);
            jobRepo.save(job);
        }
    }
}
