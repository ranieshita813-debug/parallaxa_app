package com.parallaxa.api.v1.controller;

import com.parallaxa.api.dto.ApiResponse;
import com.parallaxa.api.exception.ApiException;
import com.parallaxa.api.exception.ErrorCode;
import com.parallaxa.api.service.FileUploadService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

/**
 * v1 Upload Controller — file and image uploads.
 *
 * Endpoints:
 *   POST /api/v1/uploads — upload file (auth)
 */
@Validated
@RestController
@RequestMapping("/api/v1/uploads")
@RequiredArgsConstructor
public class UploadController extends BaseApiController {

    private final FileUploadService fileUploadService;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<Map<String, String>>> uploadFile(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestPart("file") MultipartFile file,
            HttpServletRequest request) {

        if (userDetails == null) {
            throw new ApiException(ErrorCode.UNAUTHORIZED);
        }

        if (file == null || file.isEmpty()) {
            throw new ApiException(ErrorCode.MISSING_REQUIRED_FIELD, "file");
        }

        try {
            String url = fileUploadService.uploadFile(file);
            return created(Map.of("url", url, "filename", file.getOriginalFilename()), request);
        } catch (Exception e) {
            throw new ApiException(ErrorCode.UPLOAD_FAILED, e.getMessage());
        }
    }
}
