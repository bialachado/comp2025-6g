package pt.up.fe.comp2025.optimization;

import org.specs.comp.ollir.Element;
import org.specs.comp.ollir.Method;
import org.specs.comp.ollir.Operand;
import org.specs.comp.ollir.inst.Instruction;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.ReportType;
import pt.up.fe.comp.jmm.report.Stage;

import java.util.*;

/**
 * This class holds details about a method, including its instructions,
 * interference graph, and register allocation information.
 * It provides methods to build the interference graph, apply register coloring,
 * and allocate registers based on the interference graph.
 */
public class MethodDetails {
    private Method methodObj;
    private Map<Instruction, InstructionDetails> instInfoMap;
    private InterferenceGraph graph;
    private Map<String, Integer> regMap;

    public MethodDetails(Method method) {
        this.methodObj = method;
        this.instInfoMap = new HashMap<>();
        this.graph = new InterferenceGraph();
        this.regMap = new HashMap<>();
    }

    public Map<Instruction, InstructionDetails> getInstructionInfoMap() {
        return instInfoMap;
    }

    public void buildInterferenceGraph() {
        buildGraph();
    }

    public void applyColorGraph(int maxRegisters, List<Report> reports) {
        simplifyGraph(maxRegisters, reports);
    }

    public Map<String, Integer> getRegisterAllocation() {
        return regMap;
    }

    private List<String> extractParamNames() {
        List<String> paramNames = new ArrayList<>();
        for (Element param : methodObj.getParams()) {
            if (param instanceof Operand) paramNames.add(((Operand) param).getName());
        }
        return paramNames;
    }

    public void buildGraph() {
        Set<String> declaredVars = new HashSet<>();

        for (Instruction inst : methodObj.getInstructions()) {
            InstructionDetails info = instInfoMap.get(inst);
            if (info == null) continue;

            declaredVars.addAll(info.getDefined());
            declaredVars.addAll(info.getUsed());
        }

        declaredVars.removeAll(extractParamNames());
        declaredVars.remove("this");

        for (String varName : declaredVars) {
            graph.addLocalVariable(new InterferenceNode(varName));
        }

        for (InterferenceNode nodeA : graph.getVariableNodeList()) {
            for (InterferenceNode nodeB : graph.getVariableNodeList()) {
                if (!nodeB.getVarName().equals(nodeA.getVarName())) {
                    for (InstructionDetails info : instInfoMap.values()) {
                        Set<String> defOutUnion = new HashSet<>(info.getDefined());
                        defOutUnion.addAll(info.getLiveOut());

                        if (defOutUnion.contains(nodeA.getVarName()) && defOutUnion.contains(nodeB.getVarName())) {
                            graph.addBidirectionalEdge(nodeA, nodeB);
                        }
                    }
                }
            }
        }
    }

    public void simplifyGraph(int maxRegisters, List<Report> reports) {
        int removedCount = 0;

        for (InterferenceNode node : graph.getLocalVariableNodeList()) {
            if (node.isDeleted()) removedCount++;
        }

        while (removedCount != graph.getLocalVariableNodeList().size()) {
            int simplifiable = 0;

            for (InterferenceNode node : graph.getVariableNodeList()) {
                if (node.isDeleted()) continue;

                if (node.getEdges().size() < maxRegisters) {
                    graph.getStack().push(node);
                    node.setDeleted(true);
                    removedCount++;
                    graph.softRemoveNode(node);
                    simplifiable++;
                }
            }

            if (simplifiable == 0) {
                reports.add(new Report(
                        ReportType.ERROR,
                        Stage.OPTIMIZATION,
                        -1,
                        "Unable to allocate registers: not enough available"
                ));
                return;
            }
        }
    }

    public Map<String, Integer> getRegisterAssignments() {
        return this.regMap;
    }

    public void allocateRegisters(int maxRegisters) {
        int baseReg = methodObj.getParams().size();
        if (!methodObj.isStaticMethod()) baseReg++;

        int regIndex = baseReg;

        while (!graph.getStack().isEmpty()) {
            InterferenceNode node = graph.getStack().pop();

            while (!node.isRegisterAvailable(regIndex)) {
                regIndex++;
                if (regIndex >= maxRegisters + baseReg) return;
            }

            node.setRegister(regIndex);
        }

        for (InterferenceNode node : graph.getLocalVariableNodeList()) {
            methodObj.getVarTable().get(node.getVarName()).setVirtualReg(node.getRegister());
        }

        for (InterferenceNode node : graph.getLocalVariableNodeList()) {
            regMap.put(node.getVarName(), node.getRegister());
        }
    }
}
