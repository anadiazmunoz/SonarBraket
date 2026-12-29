package lab.braket;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ProfileTest {
    String base="from braket.circuits import Circuit\nc=Circuit()\nc.h(0)\n";
    Subset.Result modern(String body) { return Subset.analyze(base+body+"\n",Profile.NEW); }
    @Test void measurements() {
        var r=modern("c.cnot(0,1)\nc.measure([0,1])");
        assertEquals("PARTIAL",r.state);
        for(String key:List.of("NREC","NQ_MFIN","IRQ_ANALIZ_NAPP")) assertEquals(2,r.metrics.get(key),key);
        for(String key:List.of("NMI","NODM","IRQ_ANALIZ_NIRQ")) assertEquals(0,r.metrics.get(key));
        assertEquals(1,modern("c.measure(0)\nc.x(1)").metrics.get("NODM"));
        assertEquals(1,modern("c.cnot(0,1)\nc.measure([0])").metrics.get("NQ_MFIN"));
        assertFalse(modern("c.probability(0)").metrics.containsKey("NQ_MFIN"));
        assertEquals("SDK_INCOMPATIBLE",Subset.analyze(base+"c.measure(0)\n").state);
        assertThrows(IllegalArgumentException.class,()->Subset.analyze(base,"latest"));
    }
    @Test void controls() {
        assertEquals(modern("c.cnot(0,1)").values,modern("c.x(1,control=[0])").values);
        assertEquals(1,modern("c.x(1,control=[0])").metrics.get("C"));
        assertTrue(modern("c.x(0,control=[0])").metrics.isEmpty());
        assertTrue(modern("c.measure(0)\nc.measure([1,2])").metrics.isEmpty());
    }
    @Test void invalid() {
        for(String bad:List.of("c.measure([0,0])","c.measure(0)\nc.x(0)","c.measure(0)\nc.measure(0)",
            "c.measure(i)","c.measure(0)\nc.probability(0)","if cond: c.measure(0)"))
            assertTrue(modern(bad).metrics.isEmpty(),bad);
    }
    @Test void populations() {
        var r=modern("c.t(0)");
        assertEquals(6,r.metrics.get("IRQ_MODIF_NAPP"));
        assertEquals(0,r.metrics.get("IRQ_MODIF_NIRQ"));
        assertFalse(r.metrics.containsKey("IRQ_PROB_NAPP"));
        assertTrue(r.observations.contains("IRQ_PROB\tEMPTY_POPULATION\t\tselection"));
        var m=modern("b=Circuit()\nb.x(0)\nc.add_circuit(b)\nc.add_circuit(b)");
        assertEquals(2,m.metrics.get("IRQ_MODUL_NAPP"));
        assertTrue(m.observations.stream().anyMatch(x->x.startsWith("QCR11\tUNRESOLVED")));
    }
}
