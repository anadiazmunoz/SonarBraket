package lab.braket;

import java.lang.reflect.Proxy;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.sonar.api.batch.fs.*;
import org.sonar.api.batch.sensor.SensorContext;
import org.sonar.api.batch.sensor.measure.NewMeasure;
import org.sonar.api.measures.Metric;
import static org.junit.jupiter.api.Assertions.*;

class ProjectionTest {
    interface Handler { Object call(Object proxy,String method,Object[] args); }

    static <T> T stub(Class<T> type,Handler handler) {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(),new Class[]{type},
            (obj,method,args)->handler.call(obj,method.getName(),args)));
    }

    @Test void sensorProjectsOnlyResolvedFile(@org.junit.jupiter.api.io.TempDir java.nio.file.Path dir) throws Exception {
        String start="from braket.circuits import Circuit\nc=Circuit()\n";
        InputFile first=stub(InputFile.class,(p,m,a)->start+"c.h(0)\nc.cnot(0,1)\n");
        InputFile unknown=stub(InputFile.class,(p,m,a)->start+"c.h(i)\n");
        FilePredicate all=f->true;
        FilePredicates predicates=stub(FilePredicates.class,(p,m,a)->all);
        FileSystem fs=stub(FileSystem.class,(p,m,a)->m.equals("workDir")?dir.toFile():m.equals("predicates")?predicates:List.of(first,unknown));
        Map<String,Integer> saved=new LinkedHashMap<>();
        SensorContext ctx=stub(SensorContext.class,(p,m,a)->{
            if (m.equals("config")) return stub(org.sonar.api.config.Configuration.class,(x,y,z)->Optional.empty());
            if (m.equals("fileSystem")) return fs;
            assertEquals("newMeasure",m);
            return stub(NewMeasure.class,new Handler() {
                String key;
                Integer value;
                public Object call(Object self,String method,Object[] args) {
                    switch (method) {
                        case "forMetric": key=((Metric<?>)args[0]).getKey(); break;
                        case "on": assertSame(first,args[0]); break;
                        case "withValue": value=(Integer)args[0]; break;
                        case "save": assertNull(saved.put(key,value)); return null;
                        default: fail(method);
                    }
                    return self;
                }
            });
        });
        new BraketPlugin.SensorImpl().execute(ctx);
        assertEquals(Map.of("sbk_cd",2,"sbk_parallel_layers",0,"sbk_npue",2,
            "sbk_np_cp1",0,"sbk_np_cp2",1,"sbk_np_cp3",1),saved.entrySet().stream().filter(e->List.of("sbk_cd","sbk_parallel_layers","sbk_npue","sbk_np_cp1","sbk_np_cp2","sbk_np_cp3").contains(e.getKey())).collect(java.util.stream.Collectors.toMap(Map.Entry::getKey,Map.Entry::getValue)));
        assertEquals(28,saved.size());
        assertTrue(java.nio.file.Files.readString(dir.resolve("braket-subset.tsv")).contains("INDETERMINATE"));
        assertEquals(35,new BraketPlugin.Counts().getMetrics().size());
    }
}
