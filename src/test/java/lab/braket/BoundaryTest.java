package lab.braket;

import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static lab.braket.TraceTest.get;

class BoundaryTest {
    @Test void noDeclaredUniverse() {
        var r=Subset.analyze("from braket.circuits import Circuit\nancilla=Circuit()\nancilla.h(7)\n");
        assertEquals(1,r.metrics.get("NREC"));
        for(String k:List.of("CW","NAnc","N_Anc_named","N_Anc_typed")) {
            assertFalse(r.metrics.containsKey(k));
            assertTrue(Profile.diagnostics(r).contains(k+"\tNOT_APPLICABLE\t\tno-declaration-universe"));
        }
    }
    @Test void incompleteIsNotEmpty() {
        for(String s:List.of("if bit: c.x(0)","c.x(0)\nsimulator.run(c)","c.x(random())")) {
            var r=get(s);
            assertEquals("UNRESOLVED",r.state);
            assertEquals(8,Profile.diagnostics(r).size());
            assertTrue(Profile.diagnostics(r).stream().allMatch(x->x.contains("\tUNRESOLVED\t")));
        }
    }
    @Test void opportunities() {
        String one="b=Circuit()\nb.h(2)\nc.add_circuit(b)";
        assertTrue(Profile.diagnostics(get(one)).contains("IRQ_REUT_NAPP\tEMPTY_POPULATION\t\tno-opportunities"));
        var many=get(one+"\nc.add_circuit(b)\nc.add_circuit(b)");
        assertEquals(1,many.observations.stream().filter(x->x.startsWith("QCR11\tUNRESOLVED")).count());
        assertTrue(Profile.diagnostics(many).contains("IRQ_REUT_NIRQ\tUNRESOLVED\t\treview-required"));
        assertTrue(Profile.diagnostics(many).contains("IRQ_PROB_NAPP\tEMPTY_POPULATION\t\tno-opportunities"));
        var turn=get("def f(a,t): a.ry(0,t)\nf(c,0.25)\nf(c,0.5)");
        assertEquals(1,turn.metrics.get("NCPD"));
        assertTrue(turn.observations.stream().noneMatch(x->x.contains("VIOLATION")));
    }
}
