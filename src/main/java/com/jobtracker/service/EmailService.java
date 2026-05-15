package com.jobtracker.service;

import com.jobtracker.entity.JobApplication;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class EmailService {

    private final JavaMailSender mailSender;

    @Async
    public void sendFollowUpReminder(JobApplication job) {
        try {
            SimpleMailMessage msg = new SimpleMailMessage();
            msg.setTo(job.getUser().getEmail());
            msg.setSubject("Follow-up reminder: " + job.getCompanyName() + " — " + job.getJobTitle());
            msg.setText("""
                Hi %s,

                This is a reminder to follow up on your application at %s for the role of %s.

                Applied on: %s
                Current status: %s

                Good luck!
                — Job Tracker
                """.formatted(
                    job.getUser().getName(),
                    job.getCompanyName(),
                    job.getJobTitle(),
                    job.getAppliedDate(),
                    job.getStatus()
                ));
            mailSender.send(msg);
            log.info("Reminder sent to {} for job {}", job.getUser().getEmail(), job.getId());
        } catch (Exception e) {
            log.error("Failed to send reminder for job {}: {}", job.getId(), e.getMessage());
        }
    }
}
