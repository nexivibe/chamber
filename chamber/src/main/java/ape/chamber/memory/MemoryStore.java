package ape.chamber.memory;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

public interface MemoryStore {

    String store(Fact fact) throws IOException;

    List<FactResult> search(FactQuery query) throws IOException;

    Optional<Fact> get(String factId) throws IOException;

    boolean delete(String factId) throws IOException;

    void markShareable(String factId, boolean shareable) throws IOException;

    List<Fact> list(int offset, int limit) throws IOException;

    void close() throws IOException;
}
