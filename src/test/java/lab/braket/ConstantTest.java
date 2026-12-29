package lab.braket;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ConstantTest {
    String base="from braket.circuits import Circuit\nc=Circuit()\n";
    String angle="c.rx(0,math.pi/2)\nc.phaseshift(0,math.pi/4)\n";
    Subset.Result get(String code){return Subset.analyze(code,Profile.NEW);}
    @Test void generated(){
        for(String start:new String[]{"","c.h(0)\n"}){
            var r=get("import math\n"+base+start+angle);
            assertEquals(get(base+start+"c.rx(0,1.5)\nc.phaseshift(0,0.75)\n").values,r.values);
            assertFalse(r.values.isEmpty());
        }
    }
    @Test void limits(){
        String s="import math\n"+base;
        for(String d:new String[]{"0","-1","1.5","k","1000000","1+1"})
            assertEquals("UNRESOLVED",get(s+"c.rx(0,math.pi/"+d+")\n").state);
        for(String d:new String[]{"1","999999"})
            assertFalse(get(s+"c.rx(0,math.pi/"+d+")\n").values.isEmpty());
        assertEquals("UNRESOLVED",get(base+angle).state);
        assertEquals("UNRESOLVED",get(s+"def f(math):\n    c.rx(0,math.pi/2)\nf(1)\n").state);
    }
}
