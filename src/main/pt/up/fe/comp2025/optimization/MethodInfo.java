package pt.up.fe.comp2025.optimization;

import org.specs.comp.ollir.Element;
import org.specs.comp.ollir.Method;
import org.specs.comp.ollir.Operand;
import org.specs.comp.ollir.inst.Instruction;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.ReportType;
import pt.up.fe.comp.jmm.report.Stage;

import java.util.*;

public class MethodInfo {
    private Method method;
    private Map<Instruction, InstructionInfo> instructionInfoMap;
    private InterferenceGraph interferenceGraph;
    private Map<String, Integer> registerAllocation;

    public MethodInfo(Method method) {
        this.method = method;
        this.instructionInfoMap = new HashMap<>();
        this.interferenceGraph = new InterferenceGraph();
        this.registerAllocation = new HashMap<>();
    }

    public Map<Instruction, InstructionInfo> getInstructionInfoMap() {
        return instructionInfoMap;
    }

    public InterferenceGraph getInterferenceGraph() {
        return interferenceGraph;
    }

    private List<String> getMethodParamsString() {
        List<String> paramsString = new ArrayList<>();
        for (Element element : method.getParams()) {
            if (element instanceof Operand) paramsString.add(((Operand) element).getName());
        }
        return paramsString;
    }

    public void buildInterferenceGraph() {
        // Fill the graph with the method variables
        Set<String> allVariables = new HashSet<>();

        // Collect variables used in def/use
        for (Instruction instruction : method.getInstructions()) {
            InstructionInfo info = instructionInfoMap.get(instruction);
            if (info == null) continue;

            allVariables.addAll(info.getDef());
            allVariables.addAll(info.getUse());
        }

        // Remove parameters and "this"
        allVariables.removeAll(getMethodParamsString());
        allVariables.remove("this");

        // Add variables to the interference graph
        for (String var : allVariables) {
            interferenceGraph.addLocalVariable(new VariableNode(var));
        }

        // Check if variables interfere
        for (VariableNode varNode1 : interferenceGraph.getVariableNodeList()) {
            for (VariableNode varNode2 : interferenceGraph.getVariableNodeList()) {
                if (!varNode2.getVarName().equals(varNode1.getVarName())) {
                    for (InstructionInfo instructionInfo : instructionInfoMap.values()) {
                        Set<String> union = new HashSet<>(instructionInfo.getDef());
                        union.addAll(instructionInfo.getOut()); // union = Def U LiveOut

                        if (union.contains(varNode1.getVarName()) && union.contains(varNode2.getVarName())) {
                            interferenceGraph.addBidirectionalEdge(varNode1, varNode2);
                        }
                    }
                }
            }
        }
    }

    public void computeColorGraph(Integer max_registers, List<Report> reportList) {
        int deletedNodes = 0;
        for (VariableNode varNode : interferenceGraph.getLocalVariableNodeList()) {
            if (varNode.isDeleted()) deletedNodes++;
        }

        while (deletedNodes != interferenceGraph.getLocalVariableNodeList().size()) {
            int numValidNodes = 0;
            for (VariableNode varNode : interferenceGraph.getVariableNodeList()) {
                // Needed to not change
                if (varNode.isDeleted()) continue;
                if (varNode.getEdges().size() < max_registers) {
                    interferenceGraph.getStack().push(varNode);
                    varNode.setDeleted(true);
                    deletedNodes++;
                    interferenceGraph.softRemoveNode(varNode);
                    numValidNodes++;
                }
            }

            if (numValidNodes == 0) {
                reportList.add(new Report(
                        ReportType.ERROR,
                        Stage.OPTIMIZATION,
                        -1,
                        "Not enough registers for current method"
                ));
                return;
            }
        }
    }

    public Map<String, Integer> getRegisterAllocation() {
        return this.registerAllocation;
    }

    public void allocateRegisters(Integer max_registers) {
        int reg = 0;

        // For non-static methods, "this" occupies the first register
        if (!method.isStaticMethod()) {
            method.getVarTable().get("this").setVirtualReg(reg++);
        }

        // Parameters occupy the next registers
        for (Element param : method.getParams()) {
            if (param instanceof Operand operand) {
                method.getVarTable().get(operand.getName()).setVirtualReg(reg++);
            }
        }

        // Account for method parameters
        int minRegisterNum = method.getParams().size();

        // Add another register for "this"
        if (!method.isStaticMethod()) minRegisterNum++;

        int currentReg = minRegisterNum;

        while (!interferenceGraph.getStack().isEmpty()) {
            VariableNode varNode = interferenceGraph.getStack().pop();

            // Ensure registers are allocated for all variables
            while (!varNode.isRegisterAvailable(currentReg)) {
                currentReg++;
                if (currentReg >= max_registers + minRegisterNum) {
                    System.err.println("Register allocation exceeded maximum limit.");
                    return;
                }
            }

            varNode.setRegister(currentReg);
        }

        for (VariableNode varNode : interferenceGraph.getLocalVariableNodeList()) {
            method.getVarTable().get(varNode.getVarName()).setVirtualReg(varNode.getRegister());
        }

        for (VariableNode varNode : interferenceGraph.getLocalVariableNodeList()) {
            registerAllocation.put(varNode.getVarName(), varNode.getRegister());
        }

        System.out.println("VarTable keys:");
        for (String var : method.getVarTable().keySet()) {
            System.out.println(" - " + var + " -> reg " + method.getVarTable().get(var).getVirtualReg());
        }
    }
}

