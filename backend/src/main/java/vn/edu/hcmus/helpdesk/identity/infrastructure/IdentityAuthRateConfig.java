package vn.edu.hcmus.helpdesk.identity.infrastructure;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.Map;

@Configuration
public class IdentityAuthRateConfig implements WebMvcConfigurer {
    private record Window(String setting, int max, int seconds) {}
    private static final String PREFIX = "/api/v1/auth/";
    private static final Map<String, Window> WINDOWS = Map.of(
            PREFIX + "register", new Window("register", 10, 300),
            PREFIX + "resend-verification", new Window("resend", 5, 900),
            PREFIX + "verify-email", new Window("verify", 20, 900),
            PREFIX + "forgot-password", new Window("forgot", 5, 900),
            PREFIX + "reset-password", new Window("reset", 20, 900),
            PREFIX + "login", new Window("login", 30, 300),
            PREFIX + "refresh", new Window("refresh", 60, 300));

    private final ObjectProvider<IdentityRateLimits> limits;
    private final Environment config;

    public IdentityAuthRateConfig(ObjectProvider<IdentityRateLimits> limits, Environment config) {
        this.limits = limits;
        this.config = config;
        WINDOWS.values().forEach(window -> max(config, window.setting(), window.max()));
        max(config, "refresh-family", 10);
    }

    public static int max(Environment config, String setting, int fallback) {
        int value = config.getProperty("app.identity.rate." + setting, Integer.class, fallback);
        if (value < 1) throw new IllegalArgumentException("Identity rate limit must be positive: " + setting);
        return value;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new HandlerInterceptor() {
            @Override
            public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
                Window window = WINDOWS.get(request.getRequestURI());
                if (window != null && "POST".equals(request.getMethod())) {
                    response.setHeader("Cache-Control", "no-store");
                    IdentityRateLimits limiter = limits.getObject();
                    limiter.require(window.setting() + "-ip", limiter.client(request),
                            max(config, window.setting(), window.max()), window.seconds());
                }
                return true;
            }
        }).addPathPatterns(WINDOWS.keySet().toArray(String[]::new));
    }
}
