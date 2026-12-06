package vn.edu.hcmus.helpdesk.knowledge.port;

import java.io.IOException;
import java.io.InputStream;

/** Private document storage addressed exclusively by server-generated keys. */
public interface FileStoragePort {
    void store(String key, InputStream data) throws IOException;
    InputStream read(String key) throws IOException;
    void deleteQuietly(String key);
}
