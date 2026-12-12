package vn.edu.hcmus.helpdesk.common.api;

import vn.edu.hcmus.helpdesk.common.error.AppException;
import vn.edu.hcmus.helpdesk.common.error.ErrorCode;

import java.nio.charset.StandardCharsets;
import java.time.DateTimeException;
import java.time.Instant;
import java.util.Base64;
import java.util.UUID;

/** Encodes and validates opaque URL-safe keyset cursors for list endpoints. */
public final class CursorCodec {
    private static final int MAX_CURSOR_LENGTH = 512;
    private static final int MAX_NANOS = 999_999_999;

    private CursorCodec() {}

    public static String encode(String... parts) {
        String raw = String.join("|", parts);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(raw.getBytes(StandardCharsets.UTF_8));
    }

    public static String[] decode(String cursor, int expectedParts) {
        if (cursor == null || cursor.isBlank() || cursor.length() > MAX_CURSOR_LENGTH) {
            throw invalidCursor();
        }
        byte[] decoded;
        try {
            decoded = Base64.getUrlDecoder().decode(cursor);
        } catch (IllegalArgumentException ex) {
            throw invalidCursor();
        }
        String raw = new String(decoded, StandardCharsets.UTF_8);
        String[] parts = raw.split("\\|", -1);
        if (parts.length != expectedParts) {
            throw invalidCursor();
        }
        return parts;
    }

    public static Instant parseInstant(String epochSeconds, String nanos) {
        try {
            long sec = Long.parseLong(epochSeconds);
            int ns = Integer.parseInt(nanos);
            if (ns < 0 || ns > MAX_NANOS) {
                throw invalidCursor();
            }
            return Instant.ofEpochSecond(sec, ns);
        } catch (NumberFormatException | DateTimeException ex) {
            throw invalidCursor();
        }
    }

    public static UUID parseUuid(String value) {
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException ex) {
            throw invalidCursor();
        }
    }

    public static double parseDoubleHex(String hex) {
        try {
            long bits = Long.parseUnsignedLong(hex, 16);
            double value = Double.longBitsToDouble(bits);
            if (!Double.isFinite(value)) {
                throw invalidCursor();
            }
            return value;
        } catch (NumberFormatException ex) {
            throw invalidCursor();
        }
    }

    public static AppException invalidCursor() {
        return AppException.badRequest(ErrorCode.VALIDATION_FAILED, "Con trỏ phân trang không hợp lệ.");
    }
}
