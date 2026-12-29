package lab.braket;

import java.nio.file.*;
import java.util.*;
import lab.braket.internal.parsing.*;
import lab.braket.internal.parsing.ParseResult.Node;
import static lab.braket.internal.parsing.ParseResult.Kind.*;
import lab.braket.internal.quality.*;

public final class Subset {
    static final List<String> KEYS = List.of("CD","parallel_layers","NPUE","NP_CP1","NP_CP2","NP_CP3");
    static final Map<String,Integer> ARITY = Map.of("h",1,"x",1,"y",1,"z",1,
        "cnot",2,"cz",2,"swap",2,"ccnot",3);

    public static final class Result {
        public final String state;
        public final List<Integer> values;
        public final Map<String,Integer> metrics=new LinkedHashMap<>();
        public final List<String> observations=new ArrayList<>();
        Result(String state, Integer... values) {
            this.state=state;
            this.values=List.of(values);
            for (int i=0;i<values.length;i++) metrics.put(KEYS.get(i),values[i]);
        }
    }

    private static final class Stop extends RuntimeException {
        Stop(String state) { super(state); }
    }

    private final Profile profile;
    private Subset(String version) { profile=new Profile(version); }
    private final Trace trace=new Trace();
    private boolean imported, mathImported;
    private String circuit;
    private final List<StructuralMetrics.Operation> ops=new ArrayList<>();
    private final List<FlowMetrics.Step> steps=new ArrayList<>();

    private static void require(boolean valid) {
        if (!valid) throw new Stop("UNRESOLVED");
    }

    private record Gate(String name,List<String> wires,List<String> params,Node site,Scope scope) {}
    record Scope(String unit,int id,String parent) {}
    private Scope scope=new Scope("module",0,"");
    private Map<String,Node> bindings=Map.of();
    private final Map<String,Node> functions=new HashMap<>();
    private final Map<String,List<Gate>> circuits=new LinkedHashMap<>();
    private final Set<String> consumed=new HashSet<>();
    private final Set<Integer> sites=new HashSet<>();
    private final List<String> facts=new ArrayList<>();
    private int calls,expanded,visits;
    private final Set<String> invoked=new HashSet<>();
    private boolean terminal,discard;
    private Node resolve(Node n) {
        return n.kind==NAME?bindings.getOrDefault(n.value,n):n;
    }
    private boolean fresh(String name) {
        return !Set.of("Circuit","math").contains(name) && !functions.containsKey(name)
            && !circuits.containsKey(name);
    }
    private void invoke(Node call) {
        String name=call.child(0).value;
        Node fn=functions.get(name);
        require(fn!=null && !bindings.containsKey(name) && ++calls<=512);
        var params=fn.child(1).children;
        require(!params.isEmpty() && params.size()==call.children.size()-1);
        Map<String,Node> local=new HashMap<>();
        for(int i=0;i<params.size();i++) {
            Node p=params.get(i),arg=call.child(i+1);
            require(p.kind==PARAMETER && p.children.isEmpty() && arg.kind==ARGUMENT);
            Node v=resolve(arg.child(0));
            require(i==0 ? v.kind==NAME && circuits.containsKey(v.value) : v.kind==LITERAL);
            require(local.put(p.value,v)==null);
        }
        invoked.add(name);
        var previous=scope;
        var outer=bindings;
        require(active.size()<16 && active.add(name));
        scope=new Scope(name,calls,previous.unit());
        facts.add("call\tOBSERVED\t"+call.span.line+"\t"+previous.id()+"->"+calls+":"+name);
        bindings=local;
        visit(fn.last());
        bindings=outer;
        scope=previous;
        active.remove(name);
    }
    private final Set<String> active=new HashSet<>();

    private void composition(Node site,boolean inplace) {
        var yes=ModularityRules.Truth.YES;
        var no=ModularityRules.Truth.NO;
        var rule=ModularityRules.composition("s"+site.span.start,"module",
            inplace?"add_circuit":"discarded_plus",yes,inplace?yes:no,no);
        profile.add(rule,site.span.line);
        facts.add("QCR05\t"+rule.state+"\t"+site.span.line+"\t"+rule.evidence);
    }

    private String wire(Node n) {
        require(n.kind==LITERAL && n.value.matches("0|[1-9][0-9]{0,5}"));
        return n.value;
    }

    private void incorporate(Node call) {
        require(scope.id()==0 && (call.children.size()==2 || call.children.size()==3));
        Node arg=call.child(1);
        require(arg.kind==ARGUMENT && arg.child(0).kind==NAME);
        String src=arg.child(0).value;
        require(circuits.containsKey(src) && !src.equals(circuit));
        var mapping=new TreeMap<String,String>();
        if(call.children.size()==3) {
            Node opt=call.last();
            require(opt.kind==KEYWORD_ARGUMENT && opt.value.equals("target_mapping") && opt.last().kind==MAPPING);
            var pairs=opt.last().children;
            for(int i=0;i<pairs.size();i+=2)
                require(mapping.put(wire(pairs.get(i)),wire(pairs.get(i+1)))==null);
        }
        var used=new TreeSet<String>();
        for(Gate g:circuits.get(src)) used.addAll(g.wires());
        require(!used.isEmpty());
        if(mapping.isEmpty()) used.forEach(w->mapping.put(w,w));
        require(mapping.keySet().equals(used) && new HashSet<>(mapping.values()).size()==used.size());
        for(Gate g:circuits.get(src)) {
            require(++expanded<=4096);
            circuits.get(circuit).add(new Gate(g.name(),g.wires().stream().map(mapping::get).toList(),
                g.params(),g.site(),g.scope()));
        }
        profile.uses.computeIfAbsent(src,k->new ArrayList<>()).add(call.span.line);
        consumed.add(src);
        composition(call,true);
        facts.add("mapping\tOBSERVED\t"+call.span.line+"\t"+src+"->"+circuit+mapping);
    }

    private void finish() {
        var roots=new HashSet<>(circuits.keySet());
        roots.removeAll(consumed);
        require(roots.size()==1);
        for(Gate g:circuits.get(roots.iterator().next())) {
            var ordered=g.wires();
            ops.add(new StructuralMetrics.Operation(StructuralMetrics.Kind.UNITARY,ordered));
            int controls=g.name().equals("ccnot")?2:Set.of("cnot","cz").contains(g.name())?1:0;
            trace.record(g.name(),ordered,g.params(),g.site().span.start,g.site().span.line,g.scope());
            facts.add("event\tOBSERVED\t"+g.site().span.line+"\t"+(ops.size()-1)+"@"+g.site().span.start+
                "#"+g.scope().id()+" "+g.name()+ordered+g.params());
            steps.add(new FlowMetrics.Instruction(new DependencyMetrics.Op(DependencyMetrics.Kind.GATE,
                Set.copyOf(ordered),Set.of(),Set.of(),Set.copyOf(ordered.subList(0,controls)))));
        }
    }


    private void visit(Node n) {
        require(!terminal && ++visits<=30000);
        switch (n.kind) {
            case MODULE: case BLOCK: case STATEMENT:
                for (Node child:n.children) visit(child);
                return;
            case IMPORT:
                require(scope.id()==0 && circuit==null && n.children.size()==1);
                Node binding=n.child(0);
                if (binding.value.equals("math") && binding.last().value.equals("math")) {
                    require(n.value.equals("importmath"));
                    mathImported=true;
                    return;
                }
                require(!imported && binding.value.equals("Circuit") &&
                    binding.child(0).value.equals("braket.circuits.Circuit") &&
                    binding.children.size()==1);
                var api=new ModifiabilityRules.ApiEvidence("braket.circuits.Circuit",profile.version,
                    "braket/circuits/__init__.py",ModifiabilityRules.Visibility.PUBLIC,
                    ModifiabilityRules.Lifecycle.UNKNOWN,ModifiabilityRules.Truth.UNKNOWN);
                var rule=ModifiabilityRules.imports("s"+n.span.start,"module",api.symbol,
                    ModifiabilityRules.Truth.YES,api.version,List.of(api));
                facts.add("QCR06\t"+rule.state+"\t"+n.span.line+"\t"+api.symbol+"@"+api.version);
                profile.add(rule,n.span.line);
                profile.reference("module",n.span.start,n.span.line,"braket.circuits");
                profile.reference("module",binding.span.start,n.span.line,api.symbol);
                imported=true;
                return;
            case FUNCTION:
                require(scope.id()==0 && fresh(n.value) && n.children.size()==3);
                functions.put(n.value,n);
                return;
            case EXPRESSION:
                require(scope.id()==0 && n.value.equals("+") && n.children.size()==2);
                for(Node child:n.children) require(child.kind==NAME && circuits.containsKey(child.value));
                composition(n,false);
                discard=true;
                return;
            case ASSIGN:
                require(imported && scope.id()==0 && n.value.equals("=") && n.children.size()==2
                    && n.child(0).kind==NAME && fresh(n.child(0).value));
                Node rhs=n.last();
                require(rhs.kind==CALL && rhs.children.size()==1 && rhs.child(0).kind==NAME
                    && rhs.child(0).value.equals("Circuit"));
                circuit=n.child(0).value;
                profile.reference("module",rhs.span.start,rhs.span.line,"braket.circuits.Circuit");
                circuits.put(circuit,new ArrayList<>());
                return;
            case CALL:
                if(n.child(0).kind==NAME) invoke(n);
                else operation(n);
                return;
            default: throw new Stop("UNRESOLVED");
        }
    }

    private void operation(Node call) {
        Node method=call.child(0);
        require(circuit!=null && method.kind==ATTRIBUTE && method.child(0).kind==NAME
            && circuits.containsKey(resolve(method.child(0)).value));
        circuit=resolve(method.child(0)).value;
        require(!consumed.contains(circuit));
        sites.add(call.span.start);
        profile.reference(scope.unit(),call.span.start,call.span.line,"Circuit."+method.value);
        if(method.value.equals("measure") && profile.version.equals(Profile.NEW)) {
            require(scope.id()==0 && circuits.size()==1 && functions.isEmpty() && call.children.size()==2
                && call.last().kind==ARGUMENT);
            Node target=call.last().child(0);
            var targets=target.kind==LIST?target.children:List.of(target);
            require(!targets.isEmpty() && targets.size()<=256);
            require(profile.measured.isEmpty() || targets.size()==1);
            for(Node arg:targets) {
                String q=wire(arg);
                require(circuits.get(circuit).isEmpty() || circuits.get(circuit).stream().anyMatch(g->g.wires().contains(q)));
                if(profile.measured.contains(q)) throw new Stop("SDK_INCOMPATIBLE");
                profile.measure(q,call.span.line);
                facts.add("measurement\tOBSERVED\t"+call.span.line+"\t"+q);
            }
            return;
        }
        if(!profile.measured.isEmpty()) {
            require(circuits.size()==1 && scope.id()==0 && functions.isEmpty());
            if(method.value.equals("probability")) throw new Stop("SDK_INCOMPATIBLE");
        }
        if(method.value.equals("add_circuit")) { incorporate(call); return; }
        if(method.value.equals("probability")) {
            require(scope.id()==0 && call.children.size()==2 && call.last().kind==ARGUMENT);
            String q=wire(call.last().child(0));
            require(circuits.get(circuit).isEmpty() || circuits.get(circuit).stream().anyMatch(g->g.wires().contains(q)));
            facts.add("probability_target\tOBSERVED\t"+call.span.line+"\t"+q);
            terminal=true;
            return;
        }
        if(profile.version.equals(Profile.NEW) && method.value.equals("x") && call.children.size()==3
            && call.last().kind==KEYWORD_ARGUMENT && call.last().value.equals("control")) {
            Node controls=call.last().last();
            require(controls.kind==LIST && controls.children.size()==1 && call.child(1).kind==ARGUMENT);
            String ctrl=wire(resolve(controls.child(0))),target=wire(resolve(call.child(1).child(0)));
            require(!ctrl.equals(target) && ++expanded<=4096);
            var pair=List.of(ctrl,target);
            if(!Collections.disjoint(pair,profile.measured)) throw new Stop("SDK_INCOMPATIBLE");
            profile.gate(Set.copyOf(pair));
            circuits.get(circuit).add(new Gate("cnot",pair,List.of(),call,scope));
            facts.add("control\tOBSERVED\t"+call.span.line+"\tx->cnot");
            return;
        }
        if (Set.of("u","measure").contains(method.value) ||
            (method.value.equals("x") && call.children.stream().anyMatch(
                a->a.kind==KEYWORD_ARGUMENT && a.value.equals("control"))))
            throw new Stop(profile.version.equals(Profile.OLD)?"SDK_INCOMPATIBLE":"UNRESOLVED");
        int arity=ARITY.getOrDefault(method.value,-1);
        if(Set.of("s","si","t","ti","v","vi","i").contains(method.value)) arity=1;
        List<String> params=new ArrayList<>();
        int count=call.children.size()-1;
        if (Set.of("ry","rx","rz","phaseshift").contains(method.value)) {
            require(count==2 && call.last().kind==ARGUMENT);
            Node angle=resolve(call.last().child(0));
            String sign="";
            if (angle.kind==EXPRESSION && angle.value.equals("-") && angle.children.size()==1) {
                sign="-";
                angle=angle.child(0);
            }
            if (angle.kind==EXPRESSION && angle.value.equals("/") && angle.children.size()==2) {
                Node num=angle.child(0), den=angle.last();
                require(mathImported && !bindings.containsKey("math") && num.kind==ATTRIBUTE
                    && num.value.equals("pi") && num.child(0).kind==NAME && num.child(0).value.equals("math")
                    && den.kind==LITERAL && den.value.matches("[1-9][0-9]{0,5}"));
                params.add("pi:"+sign+"1/"+den.value);
            } else {
                require(angle.kind==LITERAL && angle.value.matches("(0|[1-9][0-9]{0,5})([.][0-9]{1,18})?"));
                params.add(PatternNormalizer.canonical("num:"+sign+angle.value));
            }
            count--;
            arity=1;
        }
        require(arity==count);
        Set<String> wires=new LinkedHashSet<>();
        for (int i=1;i<=count;i++) {
            Node arg=call.child(i);
            require(arg.kind==ARGUMENT && arg.children.size()==1 && resolve(arg.child(0)).kind==LITERAL);
            String wire=resolve(arg.child(0)).value;
            require(wire.matches("0|[1-9][0-9]{0,5}") && wires.add(wire));
        }
        require(++expanded<=4096);
        if(!Collections.disjoint(wires,profile.measured)) throw new Stop("SDK_INCOMPATIBLE");
        profile.gate(wires);
        circuits.get(circuit).add(new Gate(method.value,List.copyOf(wires),params,call,scope));
    }

    public static Result analyze(String text) { return analyze(text,Profile.OLD); }
    public static Result analyze(String text,String version) {
        ParseResult parsed=new PythonParser().parse(new SourceDocument("input.py",text));
        if (parsed.root.isEmpty()) return new Result(parsed.diagnostics.get(0).problem.name());
        Subset model=new Subset(version);
        try { model.visit(parsed.root.get());
            if(model.discard) {
                Result partial=new Result("PARTIAL");
                partial.observations.addAll(model.facts);
                return partial;
            }
            if(!model.profile.measured.isEmpty())
                require(model.circuits.size()==1 && model.functions.isEmpty());
            model.finish(); }
        catch (Stop stop) { return new Result(stop.getMessage()); }
        if (model.circuit==null) return new Result("UNRESOLVED");
        if (model.ops.isEmpty() && model.profile.measured.isEmpty()) {
            Result empty=new Result("EMPTY_POPULATION");
            empty.observations.addAll(model.facts);
            return empty;
        }
        Result partial=null;
        if(!model.profile.measured.isEmpty()) {
            partial=new Result("PARTIAL");
            partial.observations.addAll(model.facts);
            model.profile.publish(partial,true);
            // Only project a unitary prefix when no operation follows any read.
            if(model.ops.isEmpty() || !Integer.valueOf(0).equals(partial.metrics.get("NODM"))) return partial;
        }
        var graph=FlowMetrics.measure(model.steps);
        var counts=StructuralMetrics.measure(new StructuralMetrics.Circuit(
            Set.of(),Set.of(),model.ops,false,false,true));
        int singles=0, pairs=0;
        for (var op:model.ops) {
            if (op.operands.size()==1) singles++;
            if (op.operands.size()==2) pairs++;
        }
        Result result=new Result(partial==null?"RESOLVED":"PARTIAL",graph.metrics.depth,Math.toIntExact(graph.parallelLayers),
            Math.toIntExact(counts.gates),Math.toIntExact(counts.complexGates),pairs,singles);
        if(partial!=null) {
            result.metrics.putAll(partial.metrics);
            result.observations.addAll(partial.observations);
            return result;
        }
        result.metrics.putAll(model.trace.summarize(graph.metrics,model.steps,model.consumed.isEmpty()));
        if(!model.terminal) result.metrics.put("quantum_source_statements",model.sites.size()+model.circuits.size());
        result.observations.addAll(model.trace.observations);
        result.observations.addAll(model.facts);
        model.profile.publish(result,model.invoked.equals(model.functions.keySet()));
        return result;
    }

    public static void main(String[] args) throws Exception {
        for (String file:args) {
            Result row=analyze(Files.readString(Path.of(file)));
            System.out.println(row.state+"\t"+row.values);
        }
    }
}
