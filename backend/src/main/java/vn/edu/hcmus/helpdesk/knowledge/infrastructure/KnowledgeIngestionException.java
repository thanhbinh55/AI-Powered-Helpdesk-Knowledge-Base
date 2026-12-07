package vn.edu.hcmus.helpdesk.knowledge.infrastructure;

/** Safe failure code and retry classification for background processing. */
public class KnowledgeIngestionException extends RuntimeException {
    private final String code;
    private final boolean permanent;

    public KnowledgeIngestionException(String code, boolean permanent) {
        super(code);
        this.code = code;
        this.permanent = permanent;
    }

    public String code() { return code; }
    public boolean permanent() { return permanent; }
}
