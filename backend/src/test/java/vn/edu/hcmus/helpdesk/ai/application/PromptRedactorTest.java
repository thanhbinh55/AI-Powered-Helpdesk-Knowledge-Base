package vn.edu.hcmus.helpdesk.ai.application;

import vn.edu.hcmus.helpdesk.common.ai.PromptRedactor;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.params.provider.Arguments.arguments;

/** Cases carried over from the pre-skeleton RAG pipeline tests; the same masking applies to messages and excerpts. */
class PromptRedactorTest {

    @ParameterizedTest(name = "{0}")
    @MethodSource("cases")
    void masksSecretsAndPersonalDataButKeepsPolicyText(String name, String input, String expected) {
        assertThat(PromptRedactor.redact(input, 3000)).isEqualTo(expected);
    }

    static Stream<Arguments> cases() {
        String question = "Mật khẩu của thiết bị là gì?\nMật khẩu tối thiểu là bao nhiêu ký tự?";
        String policy = "Mã OTP: có hiệu lực 5 phút. Bấm nút nguồn trong 10 giây.";
        String battery = """
                Pin: 5000 mAh.
                **Pin:** 5 000 mAh.
                Pin là 12,5 Wh.
                """;
        return Stream.of(
                arguments("passwords with qualifiers", """
                        Mật khẩu tạm thời của tôi là temporary-placeholder
                        My password for the device is device-placeholder
                        Mật khẩu tạm thời của tôi: temporary-placeholder
                        """, "[đã ẩn]\nMy [đã ẩn]\n[đã ẩn]"),
                arguments("secret masking preserves citations", """
                        mật khẩu: abc123 [1]
                        Mật khẩu: "multi word [secret]"[2][3]
                        """, "[đã ẩn] [1]\n[đã ẩn][2][3]"),
                arguments("password reset instructions stay", """
                        Mật khẩu: tối thiểu 12 ký tự.
                        Mật khẩu mặc định cần đổi như sau: Giữ nút RESET 10 giây trước khi đặt mật khẩu mới.""",
                        """
                        Mật khẩu: tối thiểu 12 ký tự.
                        Mật khẩu mặc định cần đổi như sau: Giữ nút RESET 10 giây trước khi đặt mật khẩu mới."""),
                arguments("markdown credentials, password questions stay", """
                        **Mật khẩu**: markdown-placeholder
                        **Mã OTP:** 872695
                        `SĐT`: (090) 000 4321
                        Mật khẩu: 'tối thiểu 12 ký tự.'
                        Mật khẩu là gì? Mật khẩu: same-line-placeholder
                        """ + question, "[đã ẩn]\n".repeat(5) + question),
                arguments("codes and personal phone, expiry policy stays", """
                        Mã OTP: 123409
                        My PIN is 998760
                        Số điện thoại của tôi là +84 900 001 234
                        Mã OTP: `872695`
                        PIN: “420591”
                        SĐT: (090) 000 4321
                        """ + policy, "[đã ẩn]\nMy [đã ẩn]\n[đã ẩn]\n[đã ẩn]\n[đã ẩn]\n[đã ẩn]\n" + policy),
                arguments("unlabeled phones masked, product codes kept", """
                        Gọi giúp tôi qua 0900004321 hoặc +84 90 000 4321.
                        Số dự phòng là (090) 000-4321, 028 0000 4321 hoặc +84 (0) 90 000 4321.
                        Gọi (+84) 90 000 4321, +84 (90) 000 4321, 090  000 4321 hoặc 0900004321/0930004321.
                        Email dự phòng 0900004321@example.invalid.
                        Mã sản phẩm: 0900004321. Model TV-0900004321, ZX0900004321 và 0900004321-X.
                        **Mã sản phẩm:** 0900004321. SKU là 0900004321. Mã sản phẩm: 0900004321/0930004321.""", """
                        Gọi giúp tôi qua [đã ẩn] hoặc [đã ẩn].
                        Số dự phòng là [đã ẩn], [đã ẩn] hoặc [đã ẩn].
                        Gọi [đã ẩn], [đã ẩn], [đã ẩn] hoặc [đã ẩn].
                        Email dự phòng [email].
                        Mã sản phẩm: 0900004321. Model TV-0900004321, ZX0900004321 và 0900004321-X.
                        **Mã sản phẩm:** 0900004321. SKU là 0900004321. Mã sản phẩm: 0900004321/0930004321."""),
                arguments("unlabelled credentials and personal identifiers",
                        "Basic QUJDREVGR0g= | sk-fixturelongkey123 | eyJfixture.body.sig | 123456789012 | 4111 1111 1111 1111",
                        "[đã ẩn] | [đã ẩn] | [đã ẩn] | [đã ẩn] | [đã ẩn]"),
                arguments("labelled delivery and order fields", "Mã đơn hàng: DH-321; Địa chỉ: 12 Đường Mẫu",
                        "[đã ẩn]; [đã ẩn]"),
                arguments("qualified secrets", """
                        Mật khẩu mới: synthetic-new-secret
                        Mật khẩu hiện tại = synthetic-current-secret
                        API key mới: synthetic-api-secret
                        Mã OTP của tôi: 128649
                        Mã OTP đăng nhập: 528649
                        Mã PIN của tôi: 4286
                        Mật khẩu hiện tại là synthetic-prose-secret
                        Mật khẩu Wi‑Fi: synthetic-wifi-secret""", "[đã ẩn]\n".repeat(7) + "[đã ẩn]"),
                arguments("battery capacity kept, access PIN masked", battery + "PIN: 4821\nMã PIN: 7284 mAh",
                        battery + "[đã ẩn]\n[đã ẩn] mAh"));
    }
}
