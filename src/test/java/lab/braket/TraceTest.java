package lab.braket;

import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class TraceTest {
    static Subset.Result get(String body) {
        return Subset.analyze("from braket.circuits import Circuit\nc=Circuit()\n"+body+"\n");
    }
    static List<Integer> graph(String body) {
        var m=get(body).metrics;
        return List.of(m.get("N"),m.get("E"),m.get("P"),m.get("C"),m.get("IGDQ"));
    }
    @Test void graphs() {
        assertEquals(List.of(2,1,1,1,2),graph("c.h(0)\nc.cnot(0,1)"));
        assertEquals(List.of(2,0,2,0,2),graph("c.h(0)\nc.h(1)"));
        assertEquals(List.of(1,0,1,2,3),graph("c.ccnot(0,1,2)"));
        assertEquals(List.of(1,0,1,0,1),graph("c.swap(0,1)"));
    }
    @Test void duplicate() {
        var r=get("c.h(0)\nc.x(0)\nc.z(0)\n".repeat(2));
        assertEquals(4,r.metrics.get("NPC_Q"));
        assertEquals(2,r.metrics.get("NPD_Q"));
        assertEquals(6,r.metrics.get("OPD_Q"));
        assertEquals(6,r.metrics.get("OPT_Q"));
        assertTrue(r.observations.contains("QCR09\tVIOLATION\t3\te0:e3"));
        assertTrue(r.observations.contains("QCR09\tVIOLATION\t6\te3:e0"));
        assertEquals(0,get("c.h(0)\n".repeat(4)).metrics.get("NPD_Q"));
    }
    @Test void parameters() {
        var r=get("c.ry(0,0.25)\nc.ry(0,0.5)");
        assertEquals(1,r.metrics.get("NCPA"));
        assertEquals(0,r.metrics.get("NCPR"));
        assertEquals(0,r.metrics.get("NCPD"));
        assertTrue(r.observations.get(0).startsWith("QCR10\tOBSERVED"));
        assertEquals(0,get("c.ry(0,0.25)\n".repeat(2)).metrics.get("NCPA"));
    }
    @Test void coverage() {
        for (String code:List.of("c.ry(0,t)","for n in range(3): c.h(n)","def f(): c.x(1)",
                                  "c.measure([1])","if cond: c.x(0)"))
            assertTrue(get(code).metrics.isEmpty());
        var m=get("c.x(5)").metrics;
        assertFalse(m.containsKey("CW"));
        assertFalse(m.containsKey("NAnc"));
        assertEquals(1,m.get("NREC"));
        assertEquals(2,m.get("quantum_source_statements"));
    }
}
