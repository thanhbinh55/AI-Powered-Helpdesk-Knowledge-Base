package vn.edu.hcmus.helpdesk.common.api;

import org.junit.jupiter.api.Test;
import vn.edu.hcmus.helpdesk.common.error.AppException;
import vn.edu.hcmus.helpdesk.common.error.ErrorCode;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CursorCodecTest {

    @Test
    void encodesAndDecodesValidCursorParts() {
        Instant now = Instant.parse("2026-12-12T10:15:30.123456Z");
        UUID id = UUID.fromString("11111111-2222-3333-4444-555555555555");
        String hexScore = Long.toHexString(Double.doubleToRawLongBits(0.8125d));

        String token = CursorCodec.encode(
                "S",
                hexScore,
                Long.toString(now.getEpochSecond()),
                Integer.toString(now.getNano()),
                id.toString());

        String[] parts = CursorCodec.decode(token, 5);
        assertThat(parts).hasSize(5);
        assertThat(parts[0]).isEqualTo("S");
        assertThat(CursorCodec.parseDoubleHex(parts[1])).isEqualTo(0.8125d);
        assertThat(CursorCodec.parseInstant(parts[2], parts[3])).isEqualTo(now);
        assertThat(CursorCodec.parseUuid(parts[4])).isEqualTo(id);
    }

    @Test
    void rejectsMalformedOrOversizedCursorsAndInvalidTypedValues() {
        assertValidationError(() -> CursorCodec.decode(null, 4));
        assertValidationError(() -> CursorCodec.decode("   ", 4));
        assertValidationError(() -> CursorCodec.decode("a".repeat(513), 4));
        assertValidationError(() -> CursorCodec.decode("not!valid*base64", 4));
        assertValidationError(() -> CursorCodec.decode(CursorCodec.encode("only", "two"), 4));
        assertValidationError(() -> CursorCodec.parseInstant("not-a-number", "0"));
        assertValidationError(() -> CursorCodec.parseInstant("100", "-1"));
        assertValidationError(() -> CursorCodec.parseInstant("100", "1000000000"));
        assertValidationError(() -> CursorCodec.parseUuid("not-a-uuid"));
        assertValidationError(() -> CursorCodec.parseDoubleHex("not-hex"));
        assertValidationError(() -> CursorCodec.parseDoubleHex(
                Long.toHexString(Double.doubleToRawLongBits(Double.NaN))));
        assertValidationError(() -> CursorCodec.parseDoubleHex(
                Long.toHexString(Double.doubleToRawLongBits(Double.POSITIVE_INFINITY))));
    }

    private static void assertValidationError(Runnable call) {
        assertThatThrownBy(call::run)
                .isInstanceOf(AppException.class)
                .satisfies(ex -> assertThat(((AppException) ex).getErrorCode()).isEqualTo(ErrorCode.VALIDATION_FAILED));
    }
}
