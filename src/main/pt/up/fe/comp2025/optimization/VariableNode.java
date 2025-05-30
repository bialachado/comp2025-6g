package pt.up.fe.comp2025.optimization;

import java.util.ArrayList;
import java.util.List;

public class VariableNode {
    private final String varName;
    private List<VariableNode> edges;
    private Integer register;
    private boolean deleted;

    public VariableNode(String varName){
        this.varName = varName;
        this.edges = new ArrayList<>();
        this.register = null;
        this.deleted = false;
    }

    public boolean isDeleted(){
        return deleted;
    }

    public void setDeleted(boolean isDeleted){
        deleted = isDeleted;
    }

    public Integer getRegister() {
        return register;
    }

    public void setRegister(Integer register) {
        this.register = register;
    }

    public Integer getColor() {
        return register;
    }

    public boolean isRegBeingUsed(Integer register){
        for(VariableNode v : this.edges){
            if(register != null && register.equals(v.getRegister())){
                return true;
            }
        }
        return false;
    }

    public boolean isRegisterAvailable(Integer register){
        for(VariableNode edge: edges){
            if(register != null && register.equals(edge.getRegister())){
                return false;
            }
        }
        return true;
    }

    public String getVarName() {
        return varName;
    }

    public boolean addEdge(VariableNode destinationVar){
        return edges.add(destinationVar);
    }

    public boolean removeEdge(VariableNode destinationVar){
        return edges.remove(destinationVar);
    }

    public void clearEdges(){
        edges.clear();
    }
    public List<VariableNode> getEdges() {
        return edges;
    }
}
