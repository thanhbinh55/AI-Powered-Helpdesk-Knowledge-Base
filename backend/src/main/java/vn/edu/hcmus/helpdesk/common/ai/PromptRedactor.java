package vn.edu.hcmus.helpdesk.common.ai;

import java.text.Normalizer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Masks secrets, OTP/PIN, emails and phone numbers before ticket text or excerpts reach the LLM or the database. */
public final class PromptRedactor {
    private static final String HIDDEN_SECRET = "[đã ẩn]";
    private static final String HIDDEN_EMAIL = "[email]";
    private static final Pattern EMAIL = Pattern.compile("[\\p{L}\\p{N}._%+-]+@[\\p{L}\\p{N}.-]+\\.[\\p{L}]{2,}");
    private static final String LABEL_MARKUP = "(?:\\*\\*|`)";
    private static final String VALUE_START = "\\h*(?:" + LABEL_MARKUP + "\\h*)?(?:\\R\\h*)?";
    private static final String NUMBER_VALUE = LABEL_MARKUP + "?\\h*(?:[:=]|là\\b|is\\b)" + VALUE_START + "[\"'`“‘]?";
    private static final String NUMBER_END = "\\b[\"'`”’]?";
    private static final String CREDENTIAL_QUALIFIERS = "(?:\\h+[\\p{L}\\p{M}\\p{N}_\\p{Pd}]{1,24}){0,8}?";
    private static final String CREDENTIAL_GUIDANCE = "(?!" + CREDENTIAL_QUALIFIERS
            + "\\h+(?:cần|phải|nên|cách|hướng\\h+dẫn|must|should|requirements)\\b)";
    private static final String BATTERY_CAPACITY = NUMBER_VALUE
            + "(?:\\d{1,3}(?:[.,\\h]\\d{3})+|\\d+)(?:[.,]\\d+)?[\"'`”’]?\\h*(?:mAh|Ah|Wh)\\b";
    private static final Pattern ACCESS_CODE = Pattern.compile(
            "(?iuU)" + LABEL_MARKUP + "?\\b(?:(?:mã\\h+)?otp|mã\\h+pin|pin(?!" + BATTERY_CAPACITY + "))\\b"
            + CREDENTIAL_GUIDANCE + CREDENTIAL_QUALIFIERS + NUMBER_VALUE + "\\d(?:[ -]?\\d){3,9}" + NUMBER_END);
    private static final Pattern PHONE = Pattern.compile(
            "(?iuU)" + LABEL_MARKUP + "?\\b(?:sđt|số\\h+điện\\h+thoại(?:\\h+(?:của\\h+tôi|liên\\h+hệ))?|phone\\h+number)\\b" +
            NUMBER_VALUE + "\\+?\\(?\\d(?:[().\\h-]*\\d){6,14}" + NUMBER_END);
    private static final String PHONE_SEPARATORS = "[\\h.\\p{Pd}]*";
    private static final String PHONE_DIGIT = "(?:\\)?" + PHONE_SEPARATORS + "\\d)";
    private static final String PHONE_PREFIX = "(?:(?:\\((?=0[235789]\\d{1,2}\\)))?0"
            + "|(?:\\(\\+84\\)|\\+84|0084)" + PHONE_SEPARATORS
            + "(?:\\(0\\)" + PHONE_SEPARATORS + ")?(?:\\((?=[235789]\\d{1,2}\\)))?)";
    private static final String PHONE_NUMBER = PHONE_PREFIX
            + "(?:[35789]" + PHONE_DIGIT + "{8}|2" + PHONE_DIGIT + "{9})";
    // A numeric product code can have the same shape as a phone number.
    private static final Pattern VIETNAMESE_PHONE_IN_PROSE = Pattern.compile("(?iuU)" + LABEL_MARKUP
            + "?\\b(?:mã\\h+sản\\h+phẩm|model|sku|serial(?:\\h+number)?|số\\h+sê-ri)\\b"
            + "(?:" + NUMBER_VALUE + "|\\h+)\\d+[\\p{L}\\p{N}._/-]*"
            + "|(?<![\\p{L}\\p{M}\\p{N}_+])(?<![\\p{L}\\p{N}][./-])"
            + "(?<phone>" + PHONE_NUMBER + "(?:\\h*/\\h*" + PHONE_NUMBER + ")*)"
            + "(?![\\p{L}\\p{M}\\p{N}_]|[./-][\\p{L}\\p{N}])");
    private static final String PASSWORD_GUIDANCE = "(?:gì\\h*\\?|bao\\h+nhiêu\\h+ký\\h+tự\\h*\\?|" +
            "tối\\h+thiểu\\h+\\d{1,3}\\h+ký\\h+tự\\.?)\\h*(?=\\R|$)";
    private static final Pattern SECRET = Pattern.compile(
            "(?iuU)" + LABEL_MARKUP + "?\\b(?:bearer\\s+[a-z0-9._~+/-]{8,}|" +
            "(?:token|api[_ -]?key|password|mật\\s+khẩu)\\b" +
            CREDENTIAL_GUIDANCE + CREDENTIAL_QUALIFIERS + LABEL_MARKUP + "?\\s*(?:[:=]|\\b(?:là|is)\\b)" +
            "(?!" + VALUE_START + PASSWORD_GUIDANCE + ")" + VALUE_START
            + "[^\\r\\n]*?(?=\\h*+\\[\\d{1,3}\\]|[\\r\\n]|$))");

    private static final Pattern TOKEN = Pattern.compile(
            "(?i)\\b(?:eyJ[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+|sk-[A-Za-z0-9_-]{12,}|AIza[A-Za-z0-9_-]{20,}|Basic\\h+[A-Za-z0-9+/]{8,}={0,2})");
    private static final Pattern IDENTIFIER = Pattern.compile(
            "(?<![\\p{L}\\d])(?:\\d{9}|\\d{12}|\\d(?:[ -]?\\d){12,18})(?![\\p{L}\\d])");
    private static final Pattern ORDER = Pattern.compile(
            "(?iuU)\\b(?:mã\\h+đơn(?:\\h+hàng)?|order\\h+(?:id|number))\\h*[:=#]?\\h*[\\p{L}\\d_-]*\\d[\\p{L}\\d_-]*");
    private static final Pattern PERSONAL_FIELD = Pattern.compile(
            "(?iuU)\\b(?:họ\\h+(?:và\\h+)?tên|tên khách hàng|địa chỉ(?:\\h+giao hàng)?)\\h*[:=]\\h*[^\\r\\n;]+");

    public static String redact(String text, int limit, java.util.Collection<String> names) {
        String value = Normalizer.normalize(text, Normalizer.Form.NFC);
        for (String name : names) {
            if (name == null || name.isBlank()) continue;
            String literal = Normalizer.normalize(name.strip(), Normalizer.Form.NFC);
            value = Pattern.compile("(?iuU)(?<![\\p{L}\\p{N}])" + Pattern.quote(literal) + "(?![\\p{L}\\p{N}])")
                    .matcher(value).replaceAll(HIDDEN_SECRET);
        }
        return redact(value, limit);
    }

    private PromptRedactor() {
    }

    public static String redact(String text, int limit) {
        String normalized = Normalizer.normalize(text, Normalizer.Form.NFC);
        String redacted = SECRET.matcher(normalized).replaceAll(HIDDEN_SECRET);
        redacted = ACCESS_CODE.matcher(redacted).replaceAll(HIDDEN_SECRET);
        redacted = EMAIL.matcher(redacted).replaceAll(HIDDEN_EMAIL);
        redacted = PHONE.matcher(redacted).replaceAll(HIDDEN_SECRET);
        redacted = VIETNAMESE_PHONE_IN_PROSE.matcher(redacted).replaceAll(match ->
                match.group("phone") == null ? Matcher.quoteReplacement(match.group()) : HIDDEN_SECRET).strip();
        redacted = TOKEN.matcher(redacted).replaceAll(HIDDEN_SECRET);
        redacted = IDENTIFIER.matcher(redacted).replaceAll(HIDDEN_SECRET);
        redacted = ORDER.matcher(redacted).replaceAll(HIDDEN_SECRET);
        redacted = PERSONAL_FIELD.matcher(redacted).replaceAll(HIDDEN_SECRET);
        int length = redacted.codePointCount(0, redacted.length());
        return redacted.substring(0, redacted.offsetByCodePoints(0, Math.min(length, limit)));
    }

    public static boolean hasUnmaskedText(String text) {
        return text.replace(HIDDEN_SECRET, "").replace(HIDDEN_EMAIL, "").codePoints().anyMatch(Character::isLetterOrDigit);
    }
}
