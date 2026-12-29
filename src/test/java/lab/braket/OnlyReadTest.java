package lab.braket;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class OnlyReadTest {
    String base="from braket.circuits import Circuit\nc=Circuit()\n";
    Subset.Result get(String body){return Subset.analyze(base+body,Profile.NEW);}
    @Test void pure(){
        String body="";
        for(int i=1;i<=3;i++){
            body+="c.measure(["+(i-1)+"])\n";
            var r=get(body);
            assertEquals("PARTIAL",r.state);
            for(String key:new String[]{"NREC","NQ_MFIN"}) assertEquals(i,r.metrics.get(key));
            assertEquals(0,r.metrics.get("NODM"));
            assertTrue(r.values.isEmpty());
            assertFalse(r.metrics.containsKey("CD"));
        }
    }
    @Test void boundaries(){
        assertEquals("EMPTY_POPULATION",get("").state);
        assertTrue(get("c.measure([])\n").metrics.isEmpty());
        assertTrue(get("c.measure([0,0])\n").metrics.isEmpty());
        assertTrue(get("c.h(0)\nc.measure(1)\n").metrics.isEmpty());
        assertEquals("SDK_INCOMPATIBLE",Subset.analyze(base+"c.measure(0)\n").state);
    }
}
