package com.parallaxa.api.controller;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.parallaxa.api.entity.FaceProfile;
import com.parallaxa.api.repository.FaceProfileRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClientException;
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
    private RestTemplate restTemplate;

    @Value("${ml.api.base-url:http://localhost:8001}")
    private String mlApiBaseUrl;

    @Value("${ml.api.key:}")
    private String mlApiKey;

    public FaceRecognitionController(FaceProfileRepository repository, ObjectMapper objectMapper) {
        this.repository = repository;
        this.objectMapper = objectMapper;
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(5000);
        factory.setReadTimeout(10000);
        this.restTemplate = new RestTemplate(factory);
    }

    void setRestTemplate(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    private HttpHeaders mlHeaders() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        if (mlApiKey != null && !mlApiKey.isBlank()) {
            headers.set("X-API-Key", mlApiKey);
        }
        return headers;
    }

    @PostMapping("/enroll")
    public ResponseEntity<?> enroll(@RequestBody Map<String, String> request) throws Exception {
        String userId = request.get("userId");
        String imageBase64 = request.get("imageBase64");
        if (userId == null || userId.isBlank() || imageBase64 == null || imageBase64.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "userId and imageBase64 are required"));
        }
        if (!SAFE_USER_ID.matcher(userId).matches()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Invalid userId format"));
        }

        Map<String, Object> detectResponse;
        try {
            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(Map.of("image_base64", imageBase64), mlHeaders());
            @SuppressWarnings("unchecked")
            Map<String, Object> resp = restTemplate.postForObject(
                    mlApiBaseUrl + "/api/v1/ml/face/detect",
                    entity,
                    Map.class
            );
            detectResponse = resp;
        } catch (RestClientException ex) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(Map.of("error", "ML face service unavailable", "detail", ex.getMessage()));
        }

        if (detectResponse == null || !detectResponse.containsKey("embedding")) {
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(Map.of("error", "Failed to extract face embedding"));
        }

        FaceProfile profile = repository.findByUserId(userId).orElseGet(FaceProfile::new);
        profile.setUserId(userId);
        profile.setEmbeddingJson(objectMapper.writeValueAsString(detectResponse.get("embedding")));
        FaceProfile saved = repository.save(profile);

        return ResponseEntity.ok(Map.of(
                "status", "enrolled",
                "id", saved.getId(),
                "userId", saved.getUserId(),
                "embeddingDimensions", detectResponse.getOrDefault("embedding_dimensions", 0)
        ));
    }

    @PostMapping("/verify")
    public ResponseEntity<?> verify(@RequestBody Map<String, String> request) throws Exception {
        String userId = request.get("userId");
        String imageBase64 = request.get("imageBase64");
        if (userId == null || userId.isBlank() || imageBase64 == null || imageBase64.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "userId and imageBase64 are required"));
        }
        if (!SAFE_USER_ID.matcher(userId).matches()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Invalid userId format"));
        }

        FaceProfile stored = repository.findByUserId(userId).orElse(null);
        if (stored == null) {
            return ResponseEntity.notFound().build();
        }

        Map<String, Object> detectResponse;
        try {
            HttpEntity<Map<String, Object>> detectEntity = new HttpEntity<>(Map.of("image_base64", imageBase64), mlHeaders());
            @SuppressWarnings("unchecked")
            Map<String, Object> resp = restTemplate.postForObject(
                    mlApiBaseUrl + "/api/v1/ml/face/detect",
                    detectEntity,
                    Map.class
            );
            detectResponse = resp;
        } catch (RestClientException ex) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(Map.of("error", "ML face service unavailable", "detail", ex.getMessage()));
        }

        if (detectResponse == null || !detectResponse.containsKey("embedding")) {
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(Map.of("error", "Failed to extract face embedding"));
        }

        List<Double> storedEmbedding = objectMapper.readValue(
                stored.getEmbeddingJson(),
                new TypeReference<>() {}
        );

        Map<String, Object> verifyResponse;
        try {
            HttpEntity<Map<String, Object>> verifyEntity = new HttpEntity<>(
                    Map.of(
                            "embedding_a", storedEmbedding,
                            "embedding_b", detectResponse.get("embedding")
                    ),
                    mlHeaders()
            );
            @SuppressWarnings("unchecked")
            Map<String, Object> resp = restTemplate.postForObject(
                    mlApiBaseUrl + "/api/v1/ml/face/verify",
                    verifyEntity,
                    Map.class
            );
            verifyResponse = resp;
        } catch (RestClientException ex) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(Map.of("error", "ML face service unavailable", "detail", ex.getMessage()));
        }

        return ResponseEntity.ok(Map.of(
                "userId", userId,
                "verification", verifyResponse != null ? verifyResponse : Map.of()
        ));
    }
}
