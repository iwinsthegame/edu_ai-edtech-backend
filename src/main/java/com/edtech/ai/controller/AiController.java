package com.edtech.ai.controller;

import com.edtech.ai.dto.AskRequest;
import com.edtech.ai.service.AiService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api")
public class AiController {

    private static final Logger logger = LoggerFactory.getLogger(AiController.class);

    private final AiService aiService;

    public AiController(AiService aiService) {
        this.aiService = aiService;
    }

    @PostMapping("/ask")
    public ResponseEntity<String> ask(@Validated @RequestBody AskRequest request) {
        logger.info("Received /api/ask request with question: {} and examType: {}", 
            request.getQuestion(), request.getExamType());
        try {
            String answer = aiService.ask(request.getQuestion(), request.getExamType());
            logger.info("Returning successful response");
            return ResponseEntity.ok(answer);
        } catch (ResponseStatusException ex) {
            logger.error("Service error: {}", ex.getReason());
            return ResponseEntity.status(ex.getStatusCode()).body(ex.getReason());
        } catch (Exception ex) {
            logger.error("Unexpected error in controller", ex);
            return ResponseEntity.status(500).body("Internal server error");
        }
    }
}
