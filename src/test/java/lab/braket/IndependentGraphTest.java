package lab.braket;

import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class IndependentGraphTest {
    // Enumerate all pairs. A wire induces an edge iff no intervening gate touches it.
    String[] source={"c.h(0)","c.h(1)","c.cnot(0,1)","c.cnot(0,2)","c.ccnot(0,1,2)"};
    int[] mask={1,2,3,5,7};
    int[] controls={0,0,1,1,3};
    @Test void words() {
        for(int n=1;n<=4;n++) for(int word=0;word<Math.pow(5,n);word++) {
            int[] wires=new int[n];
            boolean[][] connected=new boolean[n][n];
            int e=0,p=0,c=0,x=word;
            var code=new StringJoiner("\n");
            for(int i=0;i<n;i++,x/=5) {
                wires[i]=mask[x%5];
                c|=controls[x%5];
                code.add(source[x%5]);
                connected[i][i]=true;
                for(int j=0;j<i;j++) {
                    int shared=wires[i]&wires[j];
                    for(int k=j+1;k<i;k++) shared&=~wires[k];
                    if(shared!=0) { e++; connected[i][j]=connected[j][i]=true; }
                }
            }
            for(int k=0;k<n;k++) for(int i=0;i<n;i++) for(int j=0;j<n;j++)
                connected[i][j]|=connected[i][k] && connected[k][j];
            for(int i=0;i<n;i++) {
                int j=0;
                while(!connected[i][j]) j++;
                if(j==i) p++;
            }
            c=Integer.bitCount(c);
            assertEquals(List.of(n,e,p,c,e-n+2*p+c),TraceTest.graph(code.toString()),code.toString());
        }
    }
}
