package lab.braket;

import java.util.*;
import lab.braket.internal.quality.*;
import static lab.braket.internal.quality.ReuseTestabilityRules.Truth.*;

final class Profile {
    static final String OLD="1.25.2", NEW="1.125.0";
    static final List<String> KEYS=List.of("NQ_MFIN","NMI","NODM","IRQ_ANALIZ_NAPP","IRQ_ANALIZ_NIRQ",
        "IRQ_MODUL_NAPP","IRQ_MODUL_NIRQ","IRQ_MODIF_NAPP","IRQ_MODIF_NIRQ");
    final String version;
    final Map<String,RuleEngine.Observation> rules=new LinkedHashMap<>();
    final Map<String,List<Integer>> uses=new TreeMap<>();
    final Map<String,Integer> lines=new HashMap<>();
    final List<Observability.Step> steps=new ArrayList<>();
    final Set<String> measured=new LinkedHashSet<>();
    final AnalysabilityRules.Trace history=new AnalysabilityRules.Trace();

    Profile(String version) {
        if(!Set.of(OLD,NEW).contains(version)) throw new IllegalArgumentException("Unverified SDK");
        this.version=version;
    }
    void add(RuleEngine.Observation o,int line) {
        String key=o.rule+"@"+o.id;
        rules.putIfAbsent(key,o);
        lines.put(key,line);
    }
    void reference(String unit,int site,int line,String symbol) {
        var entry=new ModifiabilityRules.ApiEvidence(symbol,version,"sdk_probe.py@"+version,
            ModifiabilityRules.Visibility.PUBLIC,ModifiabilityRules.Lifecycle.ACTIVE,ModifiabilityRules.Truth.UNKNOWN);
        add(ModifiabilityRules.reference(site+"/"+symbol,unit,symbol,ModifiabilityRules.Truth.YES,version,entry),line);
    }
    void gate(Set<String> wires) {
        steps.add(new Observability.Op("g"+steps.size(),Observability.Kind.OPERATION,wires,Set.of(),Set.of(),true));
    }
    void measure(String q,int line) {
        String id="m"+steps.size();
        steps.add(new Observability.Op(id,Observability.Kind.MEASURE,Set.of(q),Set.of(),Set.of("b"+measured.size()),true));
        add(history.measure(id,"module",q,"q"+q),line);
        measured.add(q);
    }

    // The remaining eight keys are diagnostics only. They are never Sonar measures.
    static List<String> diagnostics(Subset.Result result) {
        List<String> rows=new ArrayList<>();
        boolean known=result.state.equals("RESOLVED") || result.state.equals("EMPTY_POPULATION")
            || result.observations.stream().anyMatch(x->x.startsWith("measurement\t"));
        for(String k:List.of("CW","NAnc","N_Anc_named","N_Anc_typed"))
            rows.add(k+(known?"\tNOT_APPLICABLE\t\tno-declaration-universe":"\tUNRESOLVED\t\tanalysis-incomplete"));
        for(String family:List.of("IRQ_REUT","IRQ_PROB")) {
            boolean empty=result.observations.contains(family+"\tEMPTY_POPULATION\t\tselection");
            boolean review=result.observations.contains(family+"\tUNRESOLVED\t\tselection");
            for(String suffix:List.of("_NAPP","_NIRQ"))
                rows.add(family+suffix+(empty?"\tEMPTY_POPULATION\t\tno-opportunities":
                    review?"\tUNRESOLVED\t\treview-required":"\tUNRESOLVED\t\tanalysis-incomplete"));
        }
        return rows;
    }

    void publish(Subset.Result result,boolean complete) {
        var rows=result.observations;
        rows.add("sdk\tOBSERVED\t1\t"+version);
        if(!complete) return;
        if(!measured.isEmpty()) {
            var o=Observability.measure(steps);
            result.metrics.put("NREC",o.used.size());
            result.metrics.put("NMI",o.intermediate.size());
            result.metrics.put("NODM",o.postMeasurement.size());
            result.metrics.put("NQ_MFIN",o.retained.size());
            for(String q:new TreeSet<>(o.used)) rows.add("used\tOBSERVED\t\t"+q);
            for(String q:new TreeSet<>(o.retained)) rows.add("retained\tOBSERVED\t"+q+"\texplicit");
        }
        uses.forEach((name,sites)->add(ReuseTestabilityRules.encapsulation(name,"module",name,
            YES,sites.size(),UNKNOWN,NO,NO),sites.get(0)));
        for(String rule:List.of("QCR02","QCR03","QCR04","QCR07","QCR12","QCR13"))
            rows.add(rule+"\tNOT_APPLICABLE\t1\tconstruction-only");
        Map<String,Map<String,int[]>> counts=new TreeMap<>();
        Set<String> blocked=new HashSet<>();
        rules.forEach((id,o)->{
            if(o.rule!=RuleEngine.Rule.QCR05 && o.rule!=RuleEngine.Rule.QCR06)
                rows.add(o.rule+"\t"+o.state+"\t"+lines.get(id)+"\t"+o.unit+" "+o.id+" "+o.evidence);
            String group=switch(o.rule) {
                case QCR01 -> "ANALIZ";
                case QCR05 -> "MODUL";
                case QCR06,QCR08 -> "MODIF";
                case QCR11 -> "REUT";
                default -> throw new IllegalStateException();
            };
            if(o.state==RuleEngine.State.UNRESOLVED) blocked.add(group);
            if(o.state==RuleEngine.State.COMPLIANT || o.state==RuleEngine.State.VIOLATION) {
                var c=counts.computeIfAbsent(group,k->new TreeMap<>()).computeIfAbsent(o.unit,k->new int[2]);
                c[0]++;
                if(o.state==RuleEngine.State.VIOLATION) c[1]++;
            }
        });
        for(String group:List.of("ANALIZ","MODUL","MODIF","REUT","PROB")) {
            String prefix="IRQ_"+group;
            if(blocked.contains(group) || !counts.containsKey(group)) {
                rows.add(prefix+"\t"+(blocked.contains(group)?"UNRESOLVED":"EMPTY_POPULATION")+"\t\tselection");
                continue;
            }
            var units=counts.get(group);
            units.forEach((unit,pair)->{
                for(int i=0;i<2;i++) {
                    String key=prefix+(i==0?"_NAPP":"_NIRQ");
                    rows.add(key+"\tSCOPED\t"+pair[i]+"\t"+unit);
                    if(units.size()==1) result.metrics.put(key,pair[i]);
                }
            });
        }
    }
}
