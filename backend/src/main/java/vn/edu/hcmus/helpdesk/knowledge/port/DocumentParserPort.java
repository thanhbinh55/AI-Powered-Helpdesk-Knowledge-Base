package vn.edu.hcmus.helpdesk.knowledge.port;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;

/** Extracts bounded text sections while preserving PDF page references. */
public interface DocumentParserPort {
    int MAX_TEXT_CHARACTERS = 2_000_000;
    record ParsedPage(String content, Integer pageNumber) {}
    List<ParsedPage> parse(InputStream stream, String mimeType) throws IOException;
}
