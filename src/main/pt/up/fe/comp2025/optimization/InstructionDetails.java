package pt.up.fe.comp2025.optimization;

import java.util.HashSet;
import java.util.Set;

/**
 * Represents the details of an instruction in the context of register allocation.
 * This class holds information about live variables, defined variables, and used variables
 * for a specific instruction.
 */
public class InstructionDetails {
    private Set<String> liveIn;
    private Set<String> liveOut;
    private Set<String> defined;
    private Set<String> used;

    public InstructionDetails() {
        this.liveIn = new HashSet<>();
        this.liveOut = new HashSet<>();
        this.defined = new HashSet<>();
        this.used = new HashSet<>();
    }

    public Set<String> getLiveIn() {
        return liveIn;
    }

    public Set<String> getLiveOut() {
        return liveOut;
    }

    public Set<String> getDefined() {
        return defined;
    }

    public Set<String> getUsed() {
        return used;
    }

    public void setLiveIn(Set<String> in) {
        this.liveIn = in;
    }

    public void setLiveOut(Set<String> out) {
        this.liveOut = out;
    }

    public void setUsed(Set<String> used) {
        this.used = used;
    }

    public void setDefined(Set<String> defined) {
        this.defined = defined;
    }
}
