package vn.edu.hcmus.helpdesk.knowledge.infrastructure;

import org.springframework.stereotype.Component;
import vn.edu.hcmus.helpdesk.knowledge.port.DocumentParserPort;
import java.io.*;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;

/** Reads UTF-8 text and keeps Markdown headings as section boundaries. */
@Component
public class PlainTextMarkdownParser implements DocumentParserPort {
    @Override
    public List<ParsedPage> parse(InputStream stream, String mimeType) throws IOException {
        byte[] bytes = stream.readNBytes(KnowledgeFileValidator.MAX_BYTES + 1);
        if (bytes.length > KnowledgeFileValidator.MAX_BYTES) throw new KnowledgeIngestionException("FILE_TOO_LARGE", true);
        String text = StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)).toString()
                .replace("\uFEFF", "").replace("\r\n", "\n");
        if (text.length() > MAX_TEXT_CHARACTERS) throw new KnowledgeIngestionException("DOCUMENT_LIMIT_EXCEEDED", true);
        if (text.isBlank()) throw new KnowledgeIngestionException("EMPTY_DOCUMENT", true);
        String[] sections = mimeType.equals("text/markdown") ? text.split("(?m)(?=^#{1,6}\\s)") : new String[]{text};
        return Arrays.stream(sections).filter(section -> !section.isBlank())
                .map(section -> new ParsedPage(section.strip(), null)).toList();
    }
}
