package lab.braket;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ExampleTest {
    @Test void documentedExamples() throws Exception {
        var source = Files.readString(Path.of("examples/bell.py"));
        assertTrue(Technology.accepts(source, "braket"));
        var bell = Subset.analyze(source, "1.125.0");
        assertEquals("RESOLVED", bell.state);
        assertEquals(2, bell.metrics.get("CD"));
        assertEquals(2, bell.metrics.get("NPUE"));
        var reads = Subset.analyze(Files.readString(Path.of("examples/reads.py")), "1.125.0");
        assertEquals("PARTIAL", reads.state);
        assertEquals(2, reads.metrics.get("NQ_MFIN"));
    }
}
