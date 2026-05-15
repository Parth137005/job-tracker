package com.jobtracker.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.jobtracker.entity.JobApplication;
import com.jobtracker.repository.JobApplicationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class AiAnalysisService {

    @Value("${openai.api.key}")  private String apiKey;
    @Value("${openai.api.url}")  private String apiUrl;
    @Value("${openai.model}")    private String model;

    private final JobApplicationRepository jobRepo;
    private final ObjectMapper objectMapper;

    @Async
    public void analyzeAsync(JobApplication job, String resumeText) {
        try {
            String prompt = buildPrompt(resumeText, job.getJobDescription());

            WebClient client = WebClient.builder()
                    .defaultHeader("Authorization", "Bearer " + apiKey)
                    .defaultHeader("Content-Type", "application/json")
                    .build();

            Map<String, Object> requestBody = Map.of(
                "model", model,
                "messages", List.of(
                    Map.of("role", "system", "content",
                        "You are a resume analyzer. Always respond with valid JSON only, no markdown."),
                    Map.of("role", "user", "content", prompt)
                ),
                "temperature", 0.3,
                "max_tokens", 800
            );

            String raw = client.post()
                    .uri(apiUrl)
                    .bodyValue(requestBody)
                    .retrieve()
                    .bodyToMono(String.class)
                    .block();

            JsonNode root = objectMapper.readTree(raw);
            String content = root.path("choices").get(0)
                    .path("message").path("content").asText();
            JsonNode result = objectMapper.readTree(content);

            job.setMatchScore(result.path("matchScore").asInt());
            job.setMatchFeedback(content);
            jobRepo.save(job);

            log.info("AI analysis complete for job {} — score: {}", job.getId(), job.getMatchScore());

        } catch (Exception e) {
            log.error("AI analysis failed for job {}: {}", job.getId(), e.getMessage());
        }
    }

    private String buildPrompt(String resume, String jd) {
        return """
            Analyze the resume against the job description and respond ONLY with JSON:
            {
              "matchScore": <integer 0-100>,
              "summary": "<2-sentence assessment>",
              "matchedKeywords": ["<kw1>", "..."],
              "missingKeywords": ["<kw1>", "..."],
              "improvementSuggestions": "<3-point suggestion>"
            }

            RESUME:
            %s

            JOB DESCRIPTION:
            %s
            """.formatted(resume, jd);
    }
}
