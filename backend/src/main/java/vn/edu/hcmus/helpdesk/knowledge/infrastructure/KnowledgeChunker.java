package vn.edu.hcmus.helpdesk.knowledge.infrastructure;

import org.springframework.stereotype.Component;
import vn.edu.hcmus.helpdesk.knowledge.port.DocumentParserPort.ParsedPage;
import java.util.ArrayList;
import java.util.List;

/** Splits sections into bounded chunks, preferring line boundaries and preserving page numbers. */
@Component
public class KnowledgeChunker {
    // Estimate 700 tokens using 2,100 Unicode code points, with approximately 100 tokens of overlap.
    // Calibrate against Gemini's tokenizer with SCRUM-54 evaluation data.
    public static final int CHUNK_CHARACTERS = 2100;
    public static final int OVERLAP_CHARACTERS = 300;
    public static final int MAX_CHUNKS = 200;

    /** Produces ordered sections with Unicode-safe boundaries and a finite chunk count. */
    public List<ParsedPage> split(List<ParsedPage> pages) {
        List<ParsedPage> result = new ArrayList<>();
        for (ParsedPage page : pages) {
            String text = page.content();
            int start = 0;
            while (start < text.length()) {
                int available = text.codePointCount(start, text.length());
                int end = text.offsetByCodePoints(start, Math.min(CHUNK_CHARACTERS, available));
                if (end < text.length()) {
                    int line = text.lastIndexOf('\n', end - 1);
                    if (line > start + (end - start) / 2) end = line + 1;
                }
                String content = text.substring(start, end).strip();
                if (!content.isEmpty()) result.add(new ParsedPage(content, page.pageNumber()));
                if (result.size() > MAX_CHUNKS) throw new KnowledgeIngestionException("DOCUMENT_LIMIT_EXCEEDED", true);
                if (end == text.length()) break;
                int overlap = Math.min(OVERLAP_CHARACTERS, text.codePointCount(start, end) - 1);
                start = text.offsetByCodePoints(end, -overlap);
            }
        }
        if (result.isEmpty()) throw new KnowledgeIngestionException("EMPTY_DOCUMENT", true);
        return result;
    }
}
