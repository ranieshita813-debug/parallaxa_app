package com.parallaxa.api.v2.controller;

import com.parallaxa.api.dto.ApiResponse;
import com.parallaxa.api.exception.ApiException;
import com.parallaxa.api.exception.ErrorCode;
import com.parallaxa.api.service.SearchService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * v2 Search Controller — global search across users, posts, hashtags.
 *
 * Endpoints:
 *   GET /api/v2/search?q=...&type=users|posts|hashtags
 */
@Validated
@RestController
@RequestMapping("/api/v2/search")
@RequiredArgsConstructor
public class SearchController extends BaseV2Controller {

    private final SearchService searchService;

    @GetMapping
    public ResponseEntity<ApiResponse<Map<String, Object>>> search(
            @RequestParam String q,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String cursor,
            @RequestParam(defaultValue = "20") int size,
            HttpServletRequest request) {

        if (q == null || q.isBlank()) {
            throw new ApiException(ErrorCode.MISSING_REQUIRED_FIELD, "q");
        }

        String currentUserId = null;
        Map<String, Object> result = searchService.search(q, type, currentUserId);
        return ok(result, request);
    }
}
