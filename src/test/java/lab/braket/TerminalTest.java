package lab.braket;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class TerminalTest {
    String base="from braket.circuits import Circuit\nc=Circuit()\n";
    String gates="c.cnot(0,1)\nc.h(0)\nc.h(1)\nc.h(2)\n";
    Subset.Result get(String body){return Subset.analyze(base+body+"\n",Profile.NEW);}
    @Test void finalBlock(){
        String body=gates;
        for(int i=0;i<3;i++){
            body+="c.measure("+i+")\n";
            var r=get(body);
            assertEquals(List.of(2,2,4,0,1,3),r.values);
            assertEquals(get(gates).values,r.values);
            assertEquals(i+1,r.metrics.get("NQ_MFIN"));
            assertEquals(14,r.metrics.size());
            assertFalse(r.metrics.containsKey("IGDQ"));
            assertEquals("PARTIAL",r.state);
        }
    }
    @Test void jointAndInterrupted(){
        assertEquals(List.of(1,0,1,1,0,0),get("c.ccnot(0,1,2)\nc.measure([0,1])").values);
        var r=get("c.h(0)\nc.measure(0)\nc.x(1)");
        assertEquals(1,r.metrics.get("NODM"));
        assertFalse(r.metrics.containsKey("CD"));
    }
}
