package com.parallaxa.api.controller;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.parallaxa.api.entity.FaceProfile;
import com.parallaxa.api.repository.FaceProfileRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

@RestController
@RequestMapping("/api/v1/face")
public class FaceRecognitionController {

    private static final Pattern SAFE_USER_ID = Pattern.compile("^[a-zA-Z0-9_-]{1,128}$");

    private final FaceProfileRepository repository;
    private final ObjectMapper objectMapper;
    private final RestTemplate restTemplate = new RestTemplate();

    @Value("${ml.api.base-url:http://localhost:8001}")
    private String mlApiBaseUrl;

    @Value("${ml.api.key:}")
    private String mlApiKey;

    private HttpHeaders mlHeaders() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        if (mlApiKey != null && !mlApiKey.isBlank()) {
            headers.set("X-API-Key", mlApiKey);
        }
        return headers;
    }

    public FaceRecognitionController(FaceProfileRepository repository, ObjectMapper objectMapper) {
        this.repository = repository;
        this.objectMapper = objectMapper;
    }

    @PostMapping("/enroll")
    public ResponseEntity<?> enroll(@RequestBody Map<String, String> request) throws Exception {
        String userId = request.get("userId");
        String imageBase64 = request.get("imageBase64");
        if (userId == null || userId.isBlank() || imageBase64 == null || imageBase64.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "userId and imageBase64 are required"));
        }

        @SuppressWarnings("unchecked")
        Map<String, Object> detectResponse = restTemplate.postForObject(
                mlApiBaseUrl + "/api/v1/ml/face/detect",
                Map.of("image_base64", imageBase64),
                Map.class
        );

        if (detectResponse == null || !detectResponse.containsKey("embedding")) {
            return ResponseEntity.internalServerError().body(Map.of("error", "Failed to extract face embedding"));
        }

        FaceProfile profile = repository.findByUserId(userId).orElseGet(FaceProfile::new);
        profile.setUserId(userId);
        profile.setEmbeddingJson(objectMapper.writeValueAsString(detectResponse.get("embedding")));
        FaceProfile saved = repository.save(profile);

        return ResponseEntity.ok(Map.of(
                "status", "enrolled",
                "id", saved.getId(),
                "userId", saved.getUserId(),
                "embeddingDimensions", detectResponse.get("embedding_dimensions")
        ));
    }

    @PostMapping("/verify")
    public ResponseEntity<?> verify(@RequestBody Map<String, String> request) throws Exception {
        String userId = request.get("userId");
        String imageBase64 = request.get("imageBase64");
        if (userId == null || userId.isBlank() || imageBase64 == null || imageBase64.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "userId and imageBase64 are required"));
        }

        FaceProfile stored = repository.findByUserId(userId).orElse(null);
        if (stored == null) {
            return ResponseEntity.notFound().build();
        }

        @SuppressWarnings("unchecked")
        Map<String, Object> detectResponse = restTemplate.postForObject(
                mlApiBaseUrl + "/api/v1/ml/face/detect",
                Map.of("image_base64", imageBase64),
                Map.class
        );
        if (detectResponse == null || !detectResponse.containsKey("embedding")) {
            return ResponseEntity.internalServerError().body(Map.of("error", "Failed to extract face embedding"));
        }

        List<Double> storedEmbedding = objectMapper.readValue(
                stored.getEmbeddingJson(),
                new TypeReference<>() {}
        );

        @SuppressWarnings("unchecked")
        Map<String, Object> verifyResponse = restTemplate.postForObject(
                mlApiBaseUrl + "/api/v1/ml/face/verify",
                Map.of(
                        "embedding_a", storedEmbedding,
                        "embedding_b", detectResponse.get("embedding")
                ),
                Map.class
        );

        return ResponseEntity.ok(Map.of(
                "userId", userId,
                "verification", verifyResponse
        ));
    }
}
