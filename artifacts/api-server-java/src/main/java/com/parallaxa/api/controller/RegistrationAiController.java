package com.parallaxa.api.controller;

import com.parallaxa.api.entity.UserAvatar;
import com.parallaxa.api.repository.UserAvatarRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/registration")
public class RegistrationAiController {

    private final UserAvatarRepository avatarRepository;
    private final RestTemplate restTemplate = new RestTemplate();

    @Value("${ml.api.base-url:http://localhost:8001}")
    private String mlApiBaseUrl;

    @Value("${ml.api.key:}")
    private String mlApiKey;

    public RegistrationAiController(UserAvatarRepository avatarRepository) {
        this.avatarRepository = avatarRepository;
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
        HttpEntity<Map<String, String>> entity = new HttpEntity<>(request, mlHeaders());
        return ResponseEntity.ok(
                restTemplate.postForObject(mlApiBaseUrl + "/api/v1/llm/validate-name", entity, Map.class)
        );
    }

    @PostMapping("/username-suggest")
    public ResponseEntity<?> suggestUsernames(@RequestBody Map<String, Object> request) {
        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(request, mlHeaders());
        return ResponseEntity.ok(
                restTemplate.postForObject(mlApiBaseUrl + "/api/v1/ml/username-suggest", entity, Map.class)
        );
    }

    @PostMapping("/avatar/generate-and-save")
    public ResponseEntity<?> generateAndSaveAvatar(@RequestBody Map<String, String> request) {
        String userId = request.get("userId");
        String seed = request.getOrDefault("seed", userId);
        if (userId == null || userId.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "userId is required"));
        }

        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(Map.of("seed", seed), mlHeaders());
        @SuppressWarnings("unchecked")
        Map<String, Object> avatarResp = restTemplate.postForObject(
                mlApiBaseUrl + "/api/v1/ml/avatar/generate", entity, Map.class
        );
        if (avatarResp == null || !avatarResp.containsKey("data_url")) {
            return ResponseEntity.internalServerError().body(Map.of("error", "Failed to generate avatar"));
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
