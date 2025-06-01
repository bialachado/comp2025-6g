package pt.up.fe.comp2025.optimization;

import java.util.ArrayList;
import java.util.List;

/**
 * Represents a node in the interference graph used for register allocation.
 * Each node corresponds to a variable and its neighbors represent variables that interfere with it.
 */
public class InterferenceNode {
    private final String identifier;
    private List<InterferenceNode> neighbors;
    private Integer assignedRegister;
    private boolean markedAsRemoved;

    public InterferenceNode(String identifier) {
        this.identifier = identifier;
        this.neighbors = new ArrayList<>();
        this.assignedRegister = null;
        this.markedAsRemoved = false;
    }

    public boolean isDeleted() {
        return markedAsRemoved;
    }

    public void setDeleted(boolean status) {
        markedAsRemoved = status;
    }

    public String getVarName() {
        return identifier;
    }

    public Integer getRegister() {
        return assignedRegister;
    }

    public void setRegister(Integer reg) {
        this.assignedRegister = reg;
    }

    public boolean isRegisterAvailable(Integer reg) {
        if (reg == null) return false;
        for (InterferenceNode neighbor : neighbors) {
            if (reg.equals(neighbor.getRegister())) {
                return false;
            }
        }
        return true;
    }

    public List<InterferenceNode> getEdges() {
        return neighbors;
    }

    public boolean isMarked() {
        return markedAsRemoved;
    }

    public void markAsRemoved(boolean status) {
        markedAsRemoved = status;
    }

    public Integer getAssignedRegister() {
        return assignedRegister;
    }

    public Integer getColor() {
        return assignedRegister;
    }

    public boolean isRegisterInUse(Integer reg) {
        for (InterferenceNode neighbor : neighbors) {
            if (reg != null && reg.equals(neighbor.getAssignedRegister())) {
                return true;
            }
        }
        return false;
    }

    public boolean isRegisterFree(Integer reg) {
        for (InterferenceNode neighbor : neighbors) {
            if (reg != null && reg.equals(neighbor.getAssignedRegister())) {
                return false;
            }
        }
        return true;
    }

    public boolean connect(InterferenceNode node) {
        return neighbors.add(node);
    }

    public boolean disconnect(InterferenceNode node) {
        return neighbors.remove(node);
    }

    public void clearConnections() {
        neighbors.clear();
    }

    public List<InterferenceNode> getConnections() {
        return neighbors;
    }
}
