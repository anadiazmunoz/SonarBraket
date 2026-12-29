package lab.braket;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SubsetTest {
    private static final String HEADER="from braket.circuits import Circuit\nc=Circuit()\n";
    @Test void bell() {
        assertEquals(List.of(2,0,2,0,1,1),Subset.analyze(HEADER+"c.h(0)\nc.cnot(0,1)\n").values);
    }
    @Test void parallel() {
        assertEquals(List.of(1,1,2,0,0,2),Subset.analyze(HEADER+"c.h(1)\nc.x(7)\n").values);
    }
    @Test void triple() {
        assertEquals(List.of(1,0,1,1,0,0),Subset.analyze(HEADER+"c.ccnot(0,1,2)\n").values);
    }
    @Test void empty() { assertEquals("EMPTY_POPULATION",Subset.analyze(HEADER).state); }
    @Test void reject() {
        for (String invalid:List.of("c.x(i)","c.z(-1)","c.h(0)\nc.foo(1)","c.swap(0,0)",
            "d=Circuit()","d.h(1)","c.h(0).x(1)","if x: c.h(1)","c.h(0,1)"))
            assertTrue(Subset.analyze(HEADER+invalid+"\n").values.isEmpty(),invalid);
        assertTrue(Subset.analyze("from other import Circuit\nc=Circuit()\nc.h(0)\n").values.isEmpty());
    }
    @Test void incompatible() {
        for (String invalid:List.of("c.u(0,1,2,3)","c.measure([0])","c.x(1,control=[0])"))
            assertEquals("SDK_INCOMPATIBLE",Subset.analyze(HEADER+invalid+"\n").state);
    }
    @Test void syntax() { assertEquals("SYNTAX",Subset.analyze(HEADER+"c.h(\n").state); }
}
