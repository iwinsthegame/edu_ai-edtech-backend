package com.edtech.ai.service;

import org.springframework.stereotype.Service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class AiService {
    private static final Logger logger = LoggerFactory.getLogger(AiService.class);

    //private static final String OPENAI_URL = "https://api.openai.com/v1/chat/completions";
    private static final String GROQ_URL = "https://api.groq.com/openai/v1/chat/completions";


    public String ask(String question, String examType) {
        logger.info("AiService.ask called with examType: {}", examType);

        if (question == null || question.isBlank()) {
            logger.warn("Empty question received");
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Please provide a question.");
        }

        RestTemplate restTemplate = new RestTemplate();

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        String apiKey = System.getenv("GROQ_API_KEY");
        if (apiKey == null || apiKey.isBlank()) {
            logger.error("GROQ_API_KEY not configured in environment");
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "GROQ_API_KEY not configured");
        }

        headers.setBearerAuth(apiKey);

        Map<String, Object> body = new HashMap<>();
        body.put("model", "openai/gpt-oss-20b");

        List<Map<String, String>> messages = new ArrayList<>();
        String systemPrompt = buildSystemPrompt(examType);

        messages.add(Map.of(
            "role", "system",
            "content", systemPrompt
        ));
        messages.add(Map.of(
            "role", "user",
            "content", question
        ));

        body.put("messages", messages);

        HttpEntity<Map<String, Object>> entity =
            new HttpEntity<>(body, headers);

        ResponseEntity<Map> response;
        try {
            response = restTemplate.postForEntity(GROQ_URL, entity, Map.class);
        } catch (Exception ex) {
            logger.error("Groq API request failed", ex);
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Failed to call Groq API");
        }

        if (!response.getStatusCode().is2xxSuccessful()) {
            logger.error("Groq API returned non-2xx status: {}", response.getStatusCode());
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Groq API error");
        }

        Map<?, ?> responseBody = response.getBody();
        if (responseBody == null) {
            logger.error("Groq API returned empty body");
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Empty response from Groq API");
        }

        List<?> choices = (List<?>) responseBody.get("choices");
        if (choices == null || choices.isEmpty()) {
            logger.error("No choices in Groq response: {}", responseBody);
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Invalid response from Groq API");
        }

        Map<?, ?> choice = (Map<?, ?>) choices.get(0);
        Map<?, ?> message = (Map<?, ?>) choice.get("message");
        if (message == null) {
            logger.error("No message in Groq choice: {}", choice);
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Invalid response from Groq API");
        }

        Object content = message.get("content");
        String result = content != null ? content.toString() : "";
        logger.debug("Groq response content: {}", result);
        return result;
    }

    private String buildSystemPrompt(String examType) {

        String basePrompt =
            "You are an exam-focused tutor.\n" +
            "Explain concepts step-by-step in simple language.\n" +
            "Use clear headings, numbered steps, and short paragraphs.\n" +
            "Include examples when helpful.\n" +
            "Avoid unnecessary theory.\n";

        if (examType == null || examType.isBlank()) {
            return basePrompt;
        }

        switch (examType.toLowerCase()) {

            case "ssc":
                return basePrompt +
                    "Focus on speed tricks and practical understanding.\n" +
                    "Keep explanations short and exam-oriented.";

            case "dsa":
                return basePrompt +
                    "Explain using algorithms and examples.\n" +
                    "Mention time and space complexity.";

            case "interview":
                return basePrompt +
                    "Explain clearly as in a technical interview.\n" +
                    "Highlight key points and common pitfalls.";

            default:
                return basePrompt;
        }
    }
}
