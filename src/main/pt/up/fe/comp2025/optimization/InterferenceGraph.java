package pt.up.fe.comp2025.optimization;

import pt.up.fe.comp.jmm.analysis.table.Symbol;
import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.ast.JmmNode;

import java.util.*;

public class InterferenceGraph {
    private List<VariableNode> variableNodeList;
    private Stack<VariableNode> variableNodeStack;

    private Map<String, VariableNode> variableNodesMap;

    public InterferenceGraph() {
        this.variableNodeList = new ArrayList<>();
        this.variableNodeStack = new Stack<>();
        this.variableNodesMap = new HashMap<>();
    }

    public List<VariableNode> getVariableNodeList() {
        return this.variableNodeList;
    }

    public boolean addBidirectionalEdge(VariableNode origVar, VariableNode destVar) {
        return origVar.addEdge(destVar) && destVar.addEdge(origVar);
    }

    public boolean removeBidirectionalEdge(VariableNode origVar, VariableNode destVar) {
        return origVar.removeEdge(destVar) && destVar.removeEdge(origVar);
    }

    public boolean removeNode(VariableNode varNode) {
        // Remove incoming edges
        for (VariableNode var : variableNodeList) {
            if (!var.equals(varNode)) {
                var.removeEdge(varNode);
            }
        }

        // Remove node itself
        return variableNodeList.remove(varNode);
    }

    public void softRemoveNode(VariableNode varNode) {
        // Remove incoming edges
        for (VariableNode var : variableNodeList) {
            if (!var.equals(varNode)) {
                var.removeEdge(varNode);
            }
        }

        // Remove outgoing edges
        varNode.clearEdges();
    }

    public void addLocalVariable(VariableNode varNode) {
        variableNodeList.add(varNode);
    }

    public List<VariableNode> getLocalVariableNodeList() {
        return variableNodeList;
    }

    public Stack<VariableNode> getStack() {
        return variableNodeStack;
    }

    public Integer getRegister(String varName) {
        for (VariableNode node : variableNodeList) {
            if (node.getVarName().equals(varName)) {
                return node.getRegister();
            }
        }
        return null;
    }

    public int getNumColors() {
        Set<Integer> colors = new HashSet<>();
        for (VariableNode node : variableNodeList) {
            if (node.getColor() != null) {
                colors.add(node.getColor());
            }
        }
        return colors.size();
    }

    public void analyze(JmmNode root, SymbolTable symbolTable) {
        variableNodesMap = new HashMap<>();

        // Percorre os métodos do root
        List<JmmNode> methodDecls = root.getChildren();

        for (JmmNode method : methodDecls) {
            if (!method.getKind().equals("MethodDecl")) continue;

            List<Symbol> localVarsSymbols = symbolTable.getLocalVariables(method.get("name"));
            List<String> localVars = new ArrayList<>();

            for (Symbol sym : localVarsSymbols) {
                localVars.add(sym.getName());
            }

            // Cria nós para todas as variáveis locais
            for (String varName : localVars) {
                VariableNode varNode = new VariableNode(varName);
                addLocalVariable(varNode);
                variableNodesMap.put(varName, varNode);
            }

            // Obtem lista dos statements do método
            List<JmmNode> statements = method.getChildren();

            for (JmmNode stmt : statements) {
                Set<String> def = getDefinedVariables(stmt);
                Set<String> use = getUsedVariables(stmt);

                // Adiciona todas variáveis novas ao grafo, se ainda não estiverem
                for (String varName : def) {
                    if (!variableNodesMap.containsKey(varName)) {
                        VariableNode newNode = new VariableNode(varName);
                        variableNodesMap.put(varName, newNode);
                        addLocalVariable(newNode);
                    }
                }

                for (String varName : use) {
                    if (!variableNodesMap.containsKey(varName)) {
                        VariableNode newNode = new VariableNode(varName);
                        variableNodesMap.put(varName, newNode);
                        addLocalVariable(newNode);
                    }
                }
            }

            // Construir live sets para análise reversa (live variables)
            List<java.util.Set<String>> liveOut = new java.util.ArrayList<>();

            // Inicializa liveOut para cada statement como vazio
            for (int i = 0; i < statements.size(); i++) {
                liveOut.add(new java.util.HashSet<>());
            }

            boolean changed;

            // Análise de fluxo reversa para live variables
            do {
                changed = false;
                for (int i = statements.size() - 1; i >= 0; i--) {
                    JmmNode stmt = statements.get(i);
                    java.util.Set<String> liveAfter = new java.util.HashSet<>();

                    // liveOut do statement seguinte, se existir
                    if (i < statements.size() - 1) {
                        liveAfter.addAll(liveOut.get(i + 1));
                    }

                    // liveIn = (liveOut - def) ∪ use
                    java.util.Set<String> def = getDefinedVariables(stmt);
                    java.util.Set<String> use = getUsedVariables(stmt);

                    java.util.Set<String> liveIn = new java.util.HashSet<>(liveAfter);
                    liveIn.removeAll(def);
                    liveIn.addAll(use);

                    if (!liveOut.get(i).equals(liveIn)) {
                        liveOut.set(i, liveIn);
                        changed = true;
                    }
                }
            } while (changed);

            // Agora, para cada statement, cria arestas entre todas variáveis vivas juntas no liveOut
            for (java.util.Set<String> liveSet : liveOut) {
                // Para cada par de variáveis vivas, cria aresta no grafo
                String[] vars = liveSet.toArray(new String[0]);
                for (int i = 0; i < vars.length; i++) {
                    for (int j = i + 1; j < vars.length; j++) {
                        VariableNode v1 = variableNodesMap.get(vars[i]);
                        VariableNode v2 = variableNodesMap.get(vars[j]);
                        if (v1 != null && v2 != null) {
                            addBidirectionalEdge(v1, v2);
                        }
                    }
                }
            }
        }

        System.out.println("Interference graph analyzed with " + variableNodeList.size() + " variables.");
    }

    /**
     * Extrai as variáveis definidas num statement (ex: variáveis atribuídas).
     * Para simplificação, aqui só trata atribuições simples.
     */
    private java.util.Set<String> getDefinedVariables(JmmNode statement) {
        java.util.Set<String> defined = new java.util.HashSet<>();
        if (statement.getKind().equals("Assignment")) {
            JmmNode left = statement.getChild(0);
            if (left.getKind().equals("VarRef")) {
                defined.add(left.get("name"));
            }
        }
        // Pode adicionar mais casos conforme a AST
        return defined;
    }

    /**
     * Extrai as variáveis usadas num statement.
     */
    private java.util.Set<String> getUsedVariables(JmmNode statement) {
        java.util.Set<String> used = new java.util.HashSet<>();
        collectUsedVariables(statement, used);
        return used;
    }

    /**
     * Recursivamente coleta variáveis usadas num nó e seus filhos.
     */
    private void collectUsedVariables(JmmNode node, java.util.Set<String> used) {
        if (node.getKind().equals("VarRef")) {
            used.add(node.get("name"));
        }
        for (JmmNode child : node.getChildren()) {
            collectUsedVariables(child, used);
        }
    }

}
