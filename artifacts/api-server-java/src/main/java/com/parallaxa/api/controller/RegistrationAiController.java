package com.parallaxa.api.controller;

import com.parallaxa.api.entity.UserAvatar;
import com.parallaxa.api.repository.UserAvatarRepository;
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

import java.util.Map;

@RestController
@RequestMapping("/api/v1/registration")
public class RegistrationAiController {

    private final UserAvatarRepository avatarRepository;
    private RestTemplate restTemplate;

    @Value("${ml.api.base-url:http://localhost:8001}")
    private String mlApiBaseUrl;

    @Value("${ml.api.key:}")
    private String mlApiKey;

    public RegistrationAiController(UserAvatarRepository avatarRepository) {
        this.avatarRepository = avatarRepository;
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

    @PostMapping("/validate-name")
    public ResponseEntity<?> validateName(@RequestBody Map<String, String> request) {
        if (request == null || request.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Request body is required"));
        }
        try {
            HttpEntity<Map<String, String>> entity = new HttpEntity<>(request, mlHeaders());
            return ResponseEntity.ok(
                    restTemplate.postForObject(mlApiBaseUrl + "/api/v1/llm/validate-name", entity, Map.class)
            );
        } catch (RestClientException ex) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(Map.of("error", "ML LLM service unavailable", "detail", ex.getMessage()));
        }
    }

    @PostMapping("/username-suggest")
    public ResponseEntity<?> suggestUsernames(@RequestBody Map<String, Object> request) {
        if (request == null || request.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Request body is required"));
        }
        try {
            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(request, mlHeaders());
            return ResponseEntity.ok(
                    restTemplate.postForObject(mlApiBaseUrl + "/api/v1/ml/username-suggest", entity, Map.class)
            );
        } catch (RestClientException ex) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(Map.of("error", "ML username service unavailable", "detail", ex.getMessage()));
        }
    }

    @PostMapping("/avatar/generate-and-save")
    public ResponseEntity<?> generateAndSaveAvatar(@RequestBody Map<String, String> request) {
        String userId = request.get("userId");
        String seed = request.getOrDefault("seed", userId);
        if (userId == null || userId.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "userId is required"));
        }

        Map<String, Object> avatarResp;
        try {
            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(Map.of("seed", seed), mlHeaders());
            @SuppressWarnings("unchecked")
            Map<String, Object> resp = restTemplate.postForObject(
                    mlApiBaseUrl + "/api/v1/ml/avatar/generate", entity, Map.class
            );
            avatarResp = resp;
        } catch (RestClientException ex) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(Map.of("error", "ML avatar service unavailable", "detail", ex.getMessage()));
        }

        if (avatarResp == null || !avatarResp.containsKey("data_url")) {
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(Map.of("error", "Failed to generate avatar"));
        }

        String dataUrl = String.valueOf(avatarResp.get("data_url"));
        UserAvatar avatar = avatarRepository.findByUserId(userId).orElseGet(UserAvatar::new);
        avatar.setUserId(userId);
        avatar.setAvatarDataUrl(dataUrl);
        UserAvatar saved = avatarRepository.save(avatar);

        return ResponseEntity.ok(Map.of(
                "status", "saved",
                "id", saved.getId(),
                "userId", saved.getUserId(),
                "avatarDataUrl", saved.getAvatarDataUrl()
        ));
    }
}
