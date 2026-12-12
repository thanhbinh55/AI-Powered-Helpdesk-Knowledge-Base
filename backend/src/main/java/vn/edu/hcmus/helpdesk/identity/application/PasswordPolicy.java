package vn.edu.hcmus.helpdesk.identity.application;

import org.springframework.http.HttpStatus;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import vn.edu.hcmus.helpdesk.common.error.AppException;
import vn.edu.hcmus.helpdesk.common.error.ErrorCode;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Component
public final class PasswordPolicy {
    private static final Set<String> BLOCKED = Set.of(
            "12345678", "123456789012345", "1234567890123456", "123456789123456",
            "password123456789", "passwordpassword", "passwordpassword1",
            "qwertyuiopasdfgh", "iloveyouiloveyou", "letmeinletmeinletmein",
            "claruneclaruneclarune", "correcthorsebatterystaple");

    private final Set<String> compromised;

    public PasswordPolicy(@Value("${app.identity.password-blocklist-file:}") String blocklist) throws IOException {
        var hashes = new HashSet<String>();
        if (!blocklist.isBlank()) {
            try (var lines = Files.lines(Path.of(blocklist))) {
                lines.map(String::strip).filter(line -> !line.isEmpty() && !line.startsWith("#"))
                        .map(line -> line.toLowerCase(Locale.ROOT)).forEach(line -> {
                            if (!line.matches("[a-f0-9]{40}")) {
                                throw new IllegalArgumentException("Password blocklist must contain one SHA-1 digest per line");
                            }
                            hashes.add(line);
                        });
            }
            if (hashes.isEmpty()) throw new IllegalArgumentException("Password blocklist contains no hashes");
        }
        compromised = Set.copyOf(hashes);
    }

    public void validate(String field, String password) {
        int length = password.codePointCount(0, password.length());
        String canonical = password.strip().toLowerCase(Locale.ROOT);
        if (password.codePoints().allMatch(cp -> Character.isWhitespace(cp) || Character.isSpaceChar(cp))) {
            fail(field, "Mật khẩu không được để trống");
        }
        if (length < 15) fail(field, "Mật khẩu phải có ít nhất 15 ký tự");
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            fail(field, "Mật khẩu tối đa 72 byte UTF-8. Ký tự có dấu có thể chiếm nhiều byte.");
        }
        if (BLOCKED.contains(canonical) || isCompromised(password) || canonical.codePoints().distinct().limit(2).count() == 1) {
            fail(field, "Mật khẩu này quá dễ đoán. Hãy chọn một cụm mật khẩu khác.");
        }
    }

    private boolean isCompromised(String password) {
        if (compromised.isEmpty()) return false;
        try {
            var bytes = MessageDigest.getInstance("SHA-1").digest(password.getBytes(StandardCharsets.UTF_8));
            return compromised.contains(HexFormat.of().formatHex(bytes));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("Password blocklist lookup unavailable", e);
        }
    }

    public static void confirm(String password, String confirmation) {
        if (!password.equals(confirmation)) fail("confirmPassword", "Hai mật khẩu không khớp");
    }

    public static void fail(String field, String message) {
        throw new AppException(ErrorCode.VALIDATION_FAILED, message, HttpStatus.BAD_REQUEST, Map.of(field, message));
    }
}
