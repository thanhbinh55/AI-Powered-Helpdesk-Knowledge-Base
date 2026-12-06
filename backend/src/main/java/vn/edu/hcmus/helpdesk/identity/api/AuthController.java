package vn.edu.hcmus.helpdesk.identity.api;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.edu.hcmus.helpdesk.common.api.ApiResponse;
import vn.edu.hcmus.helpdesk.identity.api.dto.AuthDtos.AuthTokenResponse;
import vn.edu.hcmus.helpdesk.identity.api.dto.AuthDtos.LoginRequest;
import vn.edu.hcmus.helpdesk.identity.api.dto.AuthDtos.RegisterRequest;
import vn.edu.hcmus.helpdesk.identity.api.dto.AuthDtos.UserProfileDto;
import vn.edu.hcmus.helpdesk.identity.application.AuthApplicationService;
import vn.edu.hcmus.helpdesk.identity.application.AuthApplicationService.IssuedAuthTokens;

/**
 * Authentication REST Controller ({@code /api/v1/auth/*}).
 */
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    public static final String REFRESH_COOKIE_NAME = "clarune_refresh_token";

    private final AuthApplicationService authApplicationService;

    @PostMapping("/register")
    public ResponseEntity<ApiResponse<UserProfileDto>> register(@Valid @RequestBody RegisterRequest request) {
        UserProfileDto created = authApplicationService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.of(created));
    }

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<AuthTokenResponse>> login(@Valid @RequestBody LoginRequest request) {
        IssuedAuthTokens issued = authApplicationService.login(request);
        ResponseCookie cookie = buildRefreshCookie(issued.rawRefreshToken(), issued.refreshMaxAgeSeconds());
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                .body(ApiResponse.of(issued.body()));
    }

    @PostMapping("/refresh")
    public ResponseEntity<ApiResponse<AuthTokenResponse>> refresh(
            @CookieValue(name = REFRESH_COOKIE_NAME, required = false) String refreshToken
    ) {
        IssuedAuthTokens rotated = authApplicationService.rotateRefreshSession(refreshToken);
        ResponseCookie cookie = buildRefreshCookie(rotated.rawRefreshToken(), rotated.refreshMaxAgeSeconds());
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                .body(ApiResponse.of(rotated.body()));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(
            @CookieValue(name = REFRESH_COOKIE_NAME, required = false) String refreshToken
    ) {
        authApplicationService.logout(refreshToken);
        ResponseCookie cleared = buildRefreshCookie("", 0);
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, cleared.toString())
                .build();
    }

    private ResponseCookie buildRefreshCookie(String value, long maxAgeSeconds) {
        return ResponseCookie.from(REFRESH_COOKIE_NAME, value)
                .httpOnly(true)
                .path("/api/v1/auth")
                .sameSite("Lax")
                .maxAge(maxAgeSeconds)
                .build();
    }
}
