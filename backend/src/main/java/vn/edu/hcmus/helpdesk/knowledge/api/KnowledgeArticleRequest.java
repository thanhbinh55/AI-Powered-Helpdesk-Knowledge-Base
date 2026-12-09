package vn.edu.hcmus.helpdesk.knowledge.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

/** PR #36 Markdown contract; NUL is rejected because PostgreSQL text cannot store it. */
public record KnowledgeArticleRequest(
        @NotBlank @Size(max = 200) @Pattern(regexp = "[^\\x00\\uFEFF]*", message = "Không hỗ trợ ký tự NUL hoặc BOM") String title,
        @NotBlank @Size(max = 360_000) @Pattern(regexp = "[^\\x00]*", message = "Không hỗ trợ ký tự NUL") String content,
        @NotBlank @Size(max = 100) @Pattern(regexp = "[^\\x00]*", message = "Không hỗ trợ ký tự NUL") String category,
        @NotNull @Size(max = 20) List<@NotNull @Size(max = 50)
                @Pattern(regexp = "[^\\x00]*", message = "Không hỗ trợ ký tự NUL") String> tags,
        Integer expectedVersion) {

    public KnowledgeArticleRequest(String title, String content, String category, List<String> tags) {
        this(title, content, category, tags, null);
    }
}
