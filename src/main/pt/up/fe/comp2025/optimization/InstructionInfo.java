package pt.up.fe.comp2025.optimization;

import org.specs.comp.ollir.Method;

import java.util.HashSet;
import java.util.Set;

public class InstructionInfo {
    private Method method;
    private Set<String> in;
    private Set<String> out;
    private Set<String> def;
    private Set<String> use;

    public InstructionInfo() {
        this.in = new HashSet<>();
        this.out = new HashSet<>();
        this.def = new HashSet<>();
        this.use = new HashSet<>();
    }

    public InstructionInfo(Method method) {
        this.method = method;
    }

    public InstructionInfo(Set<String> in, Set<String> out, Set<String> def, Set<String> use) {
        this.in = in;
        this.out = out;
        this.def = def;
        this.use = use;
    }

    public Set<String> getIn() {
        return in;
    }

    public Set<String> getOut() {
        return out;
    }

    public Set<String> getDef() {
        return def;
    }

    public Set<String> getUse() {
        return use;
    }

    public void setIn(Set<String> in) {
        this.in = in;
    }

    public void setOut(Set<String> out) {
        this.out = out;
    }

    public void setDef(Set<String> def) {
        this.def = def;
    }

    public void setUse(Set<String> use) {
        this.use = use;
    }

    public boolean addIn(String in) {
        return this.in.add(in);
    }

    public boolean addOut(String out) {
        return this.out.add(out);
    }

    public boolean addDef(String def) {
        return this.def.add(def);
    }

    public boolean addUse(String use) {
        return this.use.add(use);
    }

    public boolean removeIn(String in) {
        return this.in.remove(in);
    }

    public boolean removeOut(String out) {
        return this.out.remove(out);
    }

    public boolean removeDef(String def) {
        return this.def.remove(def);
    }

    public boolean removeUse(String use) {
        return this.use.remove(use);
    }

}
