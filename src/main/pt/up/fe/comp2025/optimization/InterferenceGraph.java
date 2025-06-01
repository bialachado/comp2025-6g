package pt.up.fe.comp2025.optimization;

import java.util.*;

/**
 * Represents an interference graph used for register allocation in compiler optimization.
 * This graph contains nodes representing variables and edges representing interference between them.
 */
public class InterferenceGraph {
    private List<InterferenceNode> nodeList;
    private Stack<InterferenceNode> nodeStack;
    private Map<String, InterferenceNode> nodeLookup;

    public InterferenceGraph() {
        this.nodeList = new ArrayList<>();
        this.nodeStack = new Stack<>();
        this.nodeLookup = new HashMap<>();
    }

    public void addLocalVariable(InterferenceNode node) {
        nodeList.add(node);
        nodeLookup.put(node.getVarName(), node);
    }

    public List<InterferenceNode> getVariableNodeList() {
        return nodeList;
    }

    public List<InterferenceNode> getLocalVariableNodeList() {
        return nodeList;
    }

    public Stack<InterferenceNode> getStack() {
        return nodeStack;
    }

    public boolean addBidirectionalEdge(InterferenceNode nodeA, InterferenceNode nodeB) {
        return nodeA.connect(nodeB) && nodeB.connect(nodeA);
    }

    public void softRemoveNode(InterferenceNode targetNode) {
        for (InterferenceNode node : nodeList) {
            if (!node.equals(targetNode)) {
                node.disconnect(targetNode);
            }
        }
        targetNode.clearConnections();
    }

    public List<InterferenceNode> getNodes() {
        return this.nodeList;
    }

    public boolean addMutualConnection(InterferenceNode fromNode, InterferenceNode toNode) {
        return fromNode.connect(toNode) && toNode.connect(fromNode);
    }

    public void logicallyRemoveNode(InterferenceNode targetNode) {
        for (InterferenceNode node : nodeList) {
            if (!node.equals(targetNode)) {
                node.disconnect(targetNode);
            }
        }
        targetNode.clearConnections();
    }

    public void registerNode(InterferenceNode newNode) {
        nodeList.add(newNode);
    }

    public List<InterferenceNode> getRegisteredNodes() {
        return nodeList;
    }

    public Stack<InterferenceNode> getProcessingStack() {
        return nodeStack;
    }
}
