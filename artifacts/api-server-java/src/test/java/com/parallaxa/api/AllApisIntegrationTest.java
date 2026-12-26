package com.parallaxa.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.parallaxa.api.controller.FaceRecognitionController;
import com.parallaxa.api.controller.RegistrationAiController;
import com.parallaxa.api.entity.User;
import com.parallaxa.api.repository.UserRepository;
import dev.samstevens.totp.code.CodeGenerator;
import dev.samstevens.totp.code.DefaultCodeGenerator;
import dev.samstevens.totp.code.HashingAlgorithm;
import dev.samstevens.totp.time.SystemTimeProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.client.ExpectedCount.manyTimes;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class AllApisIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private FaceRecognitionController faceRecognitionController;

    @Autowired
    private RegistrationAiController registrationAiController;

    private static final byte[] PNG_MAGIC_BYTES = new byte[]{
            (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A,
            0x00, 0x00, 0x00, 0x0D
    };

    private static int ipCounter = 1;

    private String nextIp() {
        return "10.0.0." + (ipCounter++);
    }

    private String registerUserAndGetToken(String username, String email, String password) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v2/auth/register")
                        .header("X-Forwarded-For", nextIp())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "username", username,
                                "email", email,
                                "password", password,
                                "displayName", username + " Display",
                                "dateOfBirth", "2000-01-15"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.token").isNotEmpty())
                .andReturn();
        JsonNode root = objectMapper.readTree(res.getResponse().getContentAsString());
        return root.at("/data/token").asText();
    }

    private String getUserId(String token) throws Exception {
        MvcResult res = mockMvc.perform(get("/api/v2/auth/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).at("/data/id").asText();
    }

    @BeforeEach
    void setup() {
        // Ensure admin user exists for admin tests
        if (userRepository.findByEmail("admin@parallaxa.test").isEmpty()) {
            User admin = User.builder()
                    .id("admin-" + UUID.randomUUID())
                    .username("sysadmin")
                    .email("admin@parallaxa.test")
                    .passwordHash(passwordEncoder.encode("AdminPass123!"))
                    .displayName("System Admin")
                    .role("admin")
                    .createdAt(LocalDateTime.now())
                    .build();
            userRepository.save(admin);
        }
    }

    @Test
    @Order(1)
    void testHealthEndpoints() throws Exception {
        mockMvc.perform(get("/api/healthz"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ok"));

        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ok"));

        mockMvc.perform(get("/api/v1/health"))
                .andExpect(status().isOk())
                .andExpect(header().string("API-Version", "v1"))
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.status").value("UP"));

        mockMvc.perform(get("/api/v1/healthz"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("ok"));

        mockMvc.perform(get("/api/v2/health"))
                .andExpect(status().isOk())
                .andExpect(header().string("API-Version", "v2"))
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.status").value("UP"));

        mockMvc.perform(get("/api/v2/healthz"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.version").value("2.0.0"));
    }

    @Test
    @Order(2)
    void testAuthV1AndV2And2FAAndPasswordReset() throws Exception {
        String u1 = "authuser1_" + System.nanoTime() % 100000;
        String e1 = u1 + "@test.com";

        // v1 JSON register
        MvcResult regV1 = mockMvc.perform(post("/api/v1/auth/register")
                        .header("X-Forwarded-For", nextIp())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "username", u1,
                                "email", e1,
                                "password", "Secret123!",
                                "displayName", "Auth User One"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.token").isNotEmpty())
                .andExpect(jsonPath("$.data.user.username").value(u1))
                .andReturn();
        String token1 = objectMapper.readTree(regV1.getResponse().getContentAsString()).at("/data/token").asText();

        // Duplicate registration -> 409 Conflict
        mockMvc.perform(post("/api/v2/auth/register")
                        .header("X-Forwarded-For", nextIp())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "username", u1,
                                "email", e1,
                                "password", "Secret123!",
                                "displayName", "Dup"
                        ))))
                .andExpect(status().isConflict());

        // Multipart registration with PNG image
        String u2 = "authuser2_" + System.nanoTime() % 100000;
        MockMultipartFile faceFile = new MockMultipartFile("faceImage", "face.png", "image/png", PNG_MAGIC_BYTES);
        mockMvc.perform(multipart("/api/v2/auth/register")
                        .file(faceFile)
                        .param("username", u2)
                        .param("email", u2 + "@test.com")
                        .param("password", "Secret123!")
                        .param("displayName", "Auth User Two")
                        .param("dateOfBirth", "1999-05-05")
                        .header("X-Forwarded-For", nextIp()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.user.avatarUrl", startsWith("/uploads/")));

        // Login v1 & v2
        mockMvc.perform(post("/api/v1/auth/login")
                        .header("X-Forwarded-For", nextIp())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("email", e1, "password", "Secret123!"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.token").isNotEmpty());

        mockMvc.perform(post("/api/v2/auth/login")
                        .header("X-Forwarded-For", nextIp())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("email", e1, "password", "WrongPass!"))))
                .andExpect(status().isUnauthorized());

        // Unauthenticated /me -> 401
        mockMvc.perform(get("/api/v1/auth/me")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v2/auth/me")).andExpect(status().isUnauthorized());

        // Authenticated /me -> 200
        mockMvc.perform(get("/api/v1/auth/me").header("Authorization", "Bearer " + token1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.username").value(u1));
        mockMvc.perform(get("/api/v2/auth/me").header("Authorization", "Bearer " + token1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.username").value(u1));

        // Username availability & suggestions (v1 and v2)
        mockMvc.perform(get("/api/v1/auth/check-username").param("username", u1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.available").value(false));
        mockMvc.perform(get("/api/v2/auth/check-username").param("username", "brand_new_name_999"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.available").value(true));
        mockMvc.perform(get("/api/v1/auth/suggest-usernames").param("username", "cooluser"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.suggestions", hasSize(greaterThan(0))));
        mockMvc.perform(get("/api/v2/auth/suggest-usernames").param("username", "cooluser"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.suggestions", hasSize(greaterThan(0))));

        // 2FA setup -> enable -> login requires 2FA -> verify -> disable
        MvcResult setupRes = mockMvc.perform(post("/api/v2/auth/2fa/setup")
                        .header("Authorization", "Bearer " + token1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.secret").isNotEmpty())
                .andReturn();
        String secret = objectMapper.readTree(setupRes.getResponse().getContentAsString()).at("/data/secret").asText();

        CodeGenerator codeGenerator = new DefaultCodeGenerator(HashingAlgorithm.SHA1, 6);
        long bucket = Math.floorDiv(new SystemTimeProvider().getTime(), 30L);
        String otp = codeGenerator.generate(secret, bucket);

        mockMvc.perform(post("/api/v2/auth/2fa/enable")
                        .header("Authorization", "Bearer " + token1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("code", otp))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v2/auth/login")
                        .header("X-Forwarded-For", nextIp())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("email", e1, "password", "Secret123!"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.twoFactorRequired").value(true));

        mockMvc.perform(post("/api/v2/auth/2fa/verify")
                        .header("X-Forwarded-For", nextIp())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("email", e1, "code", otp))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.token").isNotEmpty());

        mockMvc.perform(post("/api/v2/auth/2fa/disable")
                        .header("Authorization", "Bearer " + token1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("code", otp))))
                .andExpect(status().isOk());

        // Forgot & Reset password
        mockMvc.perform(post("/api/v2/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("email", e1))))
                .andExpect(status().isAccepted());

        User uEntity = userRepository.findByEmail(e1).orElseThrow();
        String resetToken = uEntity.getResetPasswordToken();
        mockMvc.perform(post("/api/v2/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("token", resetToken, "password", "NewPass123!"))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v2/auth/login")
                        .header("X-Forwarded-For", nextIp())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("email", e1, "password", "NewPass123!"))))
                .andExpect(status().isOk());

        // Logout v1 & v2
        mockMvc.perform(post("/api/v1/auth/logout")).andExpect(status().isNoContent());
        mockMvc.perform(post("/api/v2/auth/logout")).andExpect(status().isNoContent());
    }

    @Test
    @Order(3)
    void testRateLimitingOnVersionedAuth() throws Exception {
        String rateLimitIp = "192.168.77.77";
        for (int i = 0; i < 5; i++) {
            mockMvc.perform(post("/api/v2/auth/login")
                            .header("X-Forwarded-For", rateLimitIp)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"email\":\"nobody@test.com\",\"password\":\"x\"}"))
                    .andExpect(status().isUnauthorized());
        }
        // 6th request from same IP should be rate limited (429)
        mockMvc.perform(post("/api/v2/auth/login")
                        .header("X-Forwarded-For", rateLimitIp)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"nobody@test.com\",\"password\":\"x\"}"))
                .andExpect(status().isTooManyRequests());
    }

    @Test
    @Order(4)
    void testUsersAndFollowGraphV1AndV2() throws Exception {
        String tokenA = registerUserAndGetToken("alice_" + System.nanoTime() % 100000, "alice_" + System.nanoTime() + "@test.com", "Pass123!");
        String tokenB = registerUserAndGetToken("bob_" + System.nanoTime() % 100000, "bob_" + System.nanoTime() + "@test.com", "Pass123!");
        String idA = getUserId(tokenA);
        String idB = getUserId(tokenB);

        // Unauthenticated /users/me -> 401 (previously matched permitAll {userId}!)
        mockMvc.perform(get("/api/v1/users/me")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v2/users/me")).andExpect(status().isUnauthorized());

        // Authenticated /users/me
        mockMvc.perform(get("/api/v2/users/me").header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(idA))
                .andExpect(jsonPath("$.data.email").isNotEmpty());

        // Update profile with null fields (tests NPE fix!)
        mockMvc.perform(put("/api/v2/users/me")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"displayName\":null,\"bio\":\"Hello Kee\",\"isPrivate\":null}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.bio").value("Hello Kee"));

        // Public profile
        mockMvc.perform(get("/api/v1/users/" + idB)).andExpect(status().isOk());
        mockMvc.perform(get("/api/v2/users/" + idB)).andExpect(status().isOk());
        mockMvc.perform(get("/api/v2/users/nonexistent-id")).andExpect(status().isNotFound());

        // Follow self -> 400
        mockMvc.perform(post("/api/v2/users/" + idA + "/follow")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isBadRequest());

        // Alice follows Bob
        mockMvc.perform(post("/api/v2/users/" + idB + "/follow")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isCreated());

        // Check followers & following (both v1 & v2 return real data!)
        mockMvc.perform(get("/api/v1/users/" + idB + "/followers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.followers", hasSize(1)))
                .andExpect(jsonPath("$.data.followers[0].id").value(idA));

        mockMvc.perform(get("/api/v2/users/" + idA + "/following"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.following", hasSize(1)))
                .andExpect(jsonPath("$.data.following[0].id").value(idB));

        // Unfollow
        mockMvc.perform(delete("/api/v2/users/" + idB + "/follow")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v2/users/" + idB + "/followers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.followers", hasSize(0)));
    }

    @Test
    @Order(5)
    void testPostsFeedLikesSavesRepostsRepliesSearchAndDelete() throws Exception {
        String tokenA = registerUserAndGetToken("posterA_" + System.nanoTime() % 100000, "posterA_" + System.nanoTime() + "@test.com", "Pass123!");
        String tokenB = registerUserAndGetToken("posterB_" + System.nanoTime() % 100000, "posterB_" + System.nanoTime() + "@test.com", "Pass123!");
        String idA = getUserId(tokenA);
        String idB = getUserId(tokenB);

        // Bob follows Alice so following feed shows Alice's posts
        mockMvc.perform(post("/api/v2/users/" + idA + "/follow")
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isCreated());

        // Unauthenticated saved posts -> 401
        mockMvc.perform(get("/api/v1/posts/saved")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v2/posts/saved")).andExpect(status().isUnauthorized());

        // Create post via JSON (v2) with hashtag
        MvcResult postRes = mockMvc.perform(post("/api/v2/posts")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "content", "Hello #parallaxa world!",
                                "hashtags", java.util.List.of("parallaxa"),
                                "location", "Dhaka"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.content").value("Hello #parallaxa world!"))
                .andReturn();
        String postId = objectMapper.readTree(postRes.getResponse().getContentAsString()).at("/data/id").asText();

        // Create post via Multipart (v1)
        MockMultipartFile img = new MockMultipartFile("image", "pic.png", "image/png", PNG_MAGIC_BYTES);
        MvcResult postResV1 = mockMvc.perform(multipart("/api/v1/posts")
                        .file(img)
                        .param("content", "Multipart post")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.imageUrl", startsWith("/uploads/")))
                .andReturn();
        String postIdV1 = objectMapper.readTree(postResV1.getResponse().getContentAsString()).at("/data/id").asText();

        // Public feed (v1 and v2) without auth
        mockMvc.perform(get("/api/v1/posts"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.posts", hasSize(greaterThanOrEqualTo(2))));
        mockMvc.perform(get("/api/v2/posts"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items", hasSize(greaterThanOrEqualTo(2))));

        // Explore & Following feeds
        mockMvc.perform(get("/api/v2/posts/explore"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items", hasSize(greaterThanOrEqualTo(2))));
        mockMvc.perform(get("/api/v2/posts/following").header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items", hasSize(greaterThanOrEqualTo(2))));

        // User posts (both /users/{id}/posts and /posts/users/{id})
        mockMvc.perform(get("/api/v2/users/" + idA + "/posts"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items", hasSize(2)));
        mockMvc.perform(get("/api/v2/posts/users/" + idA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items", hasSize(2)));

        // Like & Unlike
        mockMvc.perform(post("/api/v2/posts/" + postId + "/like").header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.liked").value(true));
        mockMvc.perform(delete("/api/v2/posts/" + postId + "/like").header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.liked").value(false));

        // Save, Get Saved, Unsave
        mockMvc.perform(post("/api/v2/posts/" + postId + "/save").header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.saved").value(true));
        mockMvc.perform(get("/api/v2/posts/saved").header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items", hasSize(1)));
        mockMvc.perform(delete("/api/v2/posts/" + postId + "/save").header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isOk());

        // Reply & Get Replies
        mockMvc.perform(post("/api/v2/posts")
                        .header("Authorization", "Bearer " + tokenB)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "content", "Nice post!",
                                "parentPostId", postId
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.parentPostId").value(postId));

        mockMvc.perform(get("/api/v2/posts/" + postId + "/replies"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items", hasSize(1)));

        // Repost & duplicate repost -> 409
        mockMvc.perform(post("/api/v2/posts/" + postId + "/repost")
                        .header("Authorization", "Bearer " + tokenB)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"Sharing this\"}"))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/v2/posts/" + postId + "/repost")
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isConflict());

        // Search without type parameter (tests default 'all' fix!)
        mockMvc.perform(get("/api/v1/search").param("q", "parallaxa"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.posts", hasSize(greaterThanOrEqualTo(1))))
                .andExpect(jsonPath("$.data.hashtags", hasSize(greaterThanOrEqualTo(1))));
        mockMvc.perform(get("/api/v2/search").param("q", "parallaxa"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.posts", hasSize(greaterThanOrEqualTo(1))));

        // Delete post: non-owner -> 403, owner -> 204 (tests swapped args fix!)
        mockMvc.perform(delete("/api/v2/posts/" + postId).header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/v2/posts/" + postId).header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isNoContent());
        mockMvc.perform(delete("/api/v1/posts/" + postIdV1).header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isNoContent());
    }

    @Test
    @Order(6)
    void testMessagingAndNotificationsAndStoriesAndUploads() throws Exception {
        String tokenA = registerUserAndGetToken("msgA_" + System.nanoTime() % 100000, "msgA_" + System.nanoTime() + "@test.com", "Pass123!");
        String tokenB = registerUserAndGetToken("msgB_" + System.nanoTime() % 100000, "msgB_" + System.nanoTime() + "@test.com", "Pass123!");
        String tokenC = registerUserAndGetToken("msgC_" + System.nanoTime() % 100000, "msgC_" + System.nanoTime() + "@test.com", "Pass123!");
        String idB = getUserId(tokenB);

        // Start conversation
        MvcResult convRes = mockMvc.perform(post("/api/v2/messages/start/" + idB)
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").isNotEmpty())
                .andReturn();
        String convId = objectMapper.readTree(convRes.getResponse().getContentAsString()).at("/data/id").asText();

        // Send message
        MvcResult msgRes = mockMvc.perform(post("/api/v2/messages/" + convId)
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"Hi Bob!\",\"mediaUrl\":\"/uploads/test.png\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.content").value("Hi Bob!"))
                .andExpect(jsonPath("$.data.mediaUrl").value("/uploads/test.png"))
                .andReturn();
        String msgId = objectMapper.readTree(msgRes.getResponse().getContentAsString()).at("/data/id").asText();

        // List conversations
        mockMvc.perform(get("/api/v2/messages/conversations").header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items", hasSize(1)));

        // Non-participant denied -> 403
        mockMvc.perform(get("/api/v2/messages/" + convId).header("Authorization", "Bearer " + tokenC))
                .andExpect(status().isForbidden());

        // Participant reads messages & marks read
        mockMvc.perform(get("/api/v2/messages/" + convId).header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items", hasSize(1)));
        mockMvc.perform(put("/api/v2/messages/" + msgId + "/read").header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.isRead").value(true));

        // Notifications: Alice follows Bob to generate a notification
        mockMvc.perform(post("/api/v2/users/" + idB + "/follow").header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/v2/notifications/unread-count").header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.unreadCount", greaterThanOrEqualTo(1)));

        MvcResult notifRes = mockMvc.perform(get("/api/v2/notifications").header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items", hasSize(greaterThanOrEqualTo(1))))
                .andReturn();
        String notifId = objectMapper.readTree(notifRes.getResponse().getContentAsString()).at("/data/items/0/id").asText();

        mockMvc.perform(put("/api/v2/notifications/" + notifId + "/read").header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isNoContent());
        mockMvc.perform(put("/api/v2/notifications/read-all").header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isOk());
        mockMvc.perform(delete("/api/v2/notifications/" + notifId).header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isNoContent());

        // Upload v1 & v2
        MockMultipartFile uploadFile = new MockMultipartFile("file", "avatar.png", "image/png", PNG_MAGIC_BYTES);
        mockMvc.perform(multipart("/api/v1/uploads").file(uploadFile).header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.url", startsWith("/uploads/")));
        mockMvc.perform(multipart("/api/v2/uploads").file(uploadFile).header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.url", startsWith("/uploads/")));

        // Stories
        MvcResult storyRes = mockMvc.perform(post("/api/stories")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"mediaUrl\":\"/uploads/story.png\",\"mediaType\":\"image\",\"duration\":7}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andReturn();
        String storyId = objectMapper.readTree(storyRes.getResponse().getContentAsString()).get("id").asText();

        mockMvc.perform(get("/api/stories").header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(1))));
        mockMvc.perform(post("/api/stories/" + storyId + "/view").header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isNoContent());
        mockMvc.perform(post("/api/stories/missing-story/view").header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isNotFound());
    }

    @Test
    @Order(7)
    void testAdminEndpointsV1AndV2() throws Exception {
        String normalToken = registerUserAndGetToken("normie_" + System.nanoTime() % 100000, "normie_" + System.nanoTime() + "@test.com", "Pass123!");
        String normieId = getUserId(normalToken);

        // Normal user blocked -> 403
        mockMvc.perform(get("/api/v2/admin/stats").header("Authorization", "Bearer " + normalToken))
                .andExpect(status().isForbidden());

        // Login as admin
        MvcResult adminLogin = mockMvc.perform(post("/api/v2/auth/login")
                        .header("X-Forwarded-For", nextIp())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"admin@parallaxa.test\",\"password\":\"AdminPass123!\"}"))
                .andExpect(status().isOk())
                .andReturn();
        String adminToken = objectMapper.readTree(adminLogin.getResponse().getContentAsString()).at("/data/token").asText();

        // Stats (real non-zero counts!)
        mockMvc.perform(get("/api/v1/admin/stats").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalUsers", greaterThanOrEqualTo(1)));
        mockMvc.perform(get("/api/v2/admin/stats").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalUsers", greaterThanOrEqualTo(1)));

        // List & get user
        mockMvc.perform(get("/api/v2/admin/users").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items", hasSize(greaterThanOrEqualTo(1))));
        mockMvc.perform(get("/api/v2/admin/users/" + normieId).header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(normieId));

        // Freeze -> Unfreeze -> Approve Verification
        mockMvc.perform(post("/api/v2/admin/users/" + normieId + "/freeze").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.isFrozen").value(true));
        mockMvc.perform(post("/api/v2/admin/users/" + normieId + "/unfreeze").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.isFrozen").value(false));
        mockMvc.perform(post("/api/v2/admin/users/" + normieId + "/approve-verification").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.isVerified").value(true));

        // Create a post and delete as admin
        MvcResult postRes = mockMvc.perform(post("/api/v2/posts")
                        .header("Authorization", "Bearer " + normalToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"Admin moderation target\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        String postId = objectMapper.readTree(postRes.getResponse().getContentAsString()).at("/data/id").asText();

        mockMvc.perform(delete("/api/v2/admin/posts/" + postId).header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNoContent());
    }

    @Test
    @Order(8)
    void testFaceAndRegistrationAiEndpoints() throws Exception {
        String token = registerUserAndGetToken("faceuser_" + System.nanoTime() % 100000, "face_" + System.nanoTime() + "@test.com", "Pass123!");

        // Unauthenticated face endpoint -> 401
        mockMvc.perform(post("/api/v1/face/enroll")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":\"u1\",\"imageBase64\":\"abc\"}"))
                .andExpect(status().isUnauthorized());

        // Validation check
        mockMvc.perform(post("/api/v1/face/enroll")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":\"bad id!\",\"imageBase64\":\"abc\"}"))
                .andExpect(status().isBadRequest());

        // Mock ML server for FaceRecognitionController & RegistrationAiController
        RestTemplate faceRt = new RestTemplate();
        MockRestServiceServer faceServer = MockRestServiceServer.createServer(faceRt);
        faceServer.expect(manyTimes(), requestTo("http://localhost:8001/api/v1/ml/face/detect"))
                .andRespond(withSuccess("{\"embedding\":[0.1,0.2,0.3],\"embedding_dimensions\":3}", MediaType.APPLICATION_JSON));
        faceServer.expect(manyTimes(), requestTo("http://localhost:8001/api/v1/ml/face/verify"))
                .andRespond(withSuccess("{\"match\":true,\"similarity\":0.99}", MediaType.APPLICATION_JSON));

        RestTemplate regRt = new RestTemplate();
        MockRestServiceServer regServer = MockRestServiceServer.createServer(regRt);
        regServer.expect(manyTimes(), requestTo("http://localhost:8001/api/v1/llm/validate-name"))
                .andRespond(withSuccess("{\"valid\":true}", MediaType.APPLICATION_JSON));
        regServer.expect(manyTimes(), requestTo("http://localhost:8001/api/v1/ml/username-suggest"))
                .andRespond(withSuccess("{\"suggestions\":[\"hero_1\"]}", MediaType.APPLICATION_JSON));
        regServer.expect(manyTimes(), requestTo("http://localhost:8001/api/v1/ml/avatar/generate"))
                .andRespond(withSuccess("{\"data_url\":\"data:image/png;base64,AAA\"}", MediaType.APPLICATION_JSON));

        // Inject via reflection-free package-private or Spring ReflectionTestUtils
        org.springframework.test.util.ReflectionTestUtils.setField(faceRecognitionController, "restTemplate", faceRt);
        org.springframework.test.util.ReflectionTestUtils.setField(registrationAiController, "restTemplate", regRt);

        mockMvc.perform(post("/api/v1/face/enroll")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":\"face_user_1\",\"imageBase64\":\"ZmFrZQ==\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("enrolled"));

        mockMvc.perform(post("/api/v1/face/verify")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":\"face_user_1\",\"imageBase64\":\"ZmFrZQ==\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.verification.match").value(true));

        mockMvc.perform(post("/api/v1/registration/validate-name")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Alice\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(true));

        mockMvc.perform(post("/api/v1/registration/username-suggest")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Alice\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.suggestions[0]").value("hero_1"));

        mockMvc.perform(post("/api/v1/registration/avatar/generate-and-save")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":\"face_user_1\",\"seed\":\"abc\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("saved"));
    }
}
