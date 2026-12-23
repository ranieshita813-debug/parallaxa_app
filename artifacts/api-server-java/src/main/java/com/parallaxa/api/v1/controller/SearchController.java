package com.parallaxa.api.v1.controller;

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
 * v1 Search Controller — global search across users, posts, hashtags.
 *
 * Endpoints:
 *   GET /api/v1/search?q=...&type=users|posts|hashtags — search (public)
 */
@Validated
@RestController
@RequestMapping("/api/v1/search")
@RequiredArgsConstructor
public class SearchController extends BaseApiController {

    private final SearchService searchService;

    @GetMapping
    public ResponseEntity<ApiResponse<Map<String, Object>>> search(
            @RequestParam String q,
            @RequestParam(required = false) String type,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            HttpServletRequest request) {

        if (q == null || q.isBlank()) {
            throw new ApiException(ErrorCode.MISSING_REQUIRED_FIELD, "q");
        }

        var result = searchService.search(q, type, page, size);
        return ok(paginate(ApiResponse.ok(result), page, size, (Long) result.get("total")), request);
    }
}
