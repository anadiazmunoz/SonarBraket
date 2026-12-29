package lab.braket;

import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static lab.braket.TraceTest.get;

class ScopeTest {
    @Test void reuse() {
        var r=get("def turn(a,q,t):\n    a.ry(q,t)\nc.h(0)\nturn(c,0,0.25)\nturn(c,0,0.5)");
        assertEquals("RESOLVED",r.state);
        assertTrue(r.observations.contains("QCR06\tCOMPLIANT\t1\tbraket.circuits.Circuit@1.25.2"));
        for(String key:List.of("NCPA","NCPR","NCPD")) assertEquals(1,r.metrics.get(key),r.observations.toString());
        assertFalse(r.metrics.containsKey("O"));
        assertTrue(r.observations.containsAll(List.of("NPE\tSCOPED\t2\tturn","NPE\tSCOPED\t1\tmodule",
            "NPI\tSCOPED\t1\tmodule","NUFQ\tSCOPED\t2\tturn","D\tSCOPED\t1\tturn#2")),r.observations.toString());
        assertEquals(3,r.metrics.get("quantum_source_statements"));
    }
    @Test void composition() {
        String start="b=Circuit()\nb.h(0)\n";
        var r=get(start+"c.add_circuit(b,target_mapping={0:2})\nc.add_circuit(b,target_mapping={0:5})");
        assertEquals(1,r.metrics.get("CD"),r.state);
        assertEquals(2,r.metrics.get("NREC"));
        assertFalse(r.metrics.containsKey("NUFQ"));
        assertTrue(r.observations.contains("QCR05\tCOMPLIANT\t5\tadd_circuit"));
        var dropped=get(start+"c+b");
        assertTrue(dropped.metrics.isEmpty());
        assertTrue(dropped.observations.contains("QCR05\tVIOLATION\t5\tdiscarded_plus"),dropped.state);
        for(String bad:List.of("c.add_circuit(b,target_mapping={1:3})","c.add_circuit(b)\nb.h(1)",
            "c.add_circuit(c)","def f(a): f(a)\nf(c)")) assertTrue(get(start+bad).metrics.isEmpty());
    }
    @Test void readout() {
        var r=get("c.h(5)\nc.probability(5)");
        assertEquals(1,r.metrics.get("NREC"));
        assertTrue(Collections.disjoint(r.metrics.keySet(),List.of("CW","NAnc","NQ_MFIN")));
        assertTrue(get("c.x(5)\nc.probability(0)").metrics.isEmpty());
    }
}
