package pt.up.fe.comp2025.optimization;

import org.specs.comp.ollir.*;
import org.specs.comp.ollir.inst.*;
import org.specs.comp.ollir.type.BuiltinKind;
import org.specs.comp.ollir.type.BuiltinType;
import org.specs.comp.ollir.type.Type;
import pt.up.fe.comp.jmm.ollir.OllirResult;

import java.util.*;

/**
 * This class optimizes register allocation for methods in an OLLIR representation.
 * It performs liveness analysis, builds an interference graph, colors the graph,
 * and allocates registers based on the coloring.
 */
public class RegisterAllocationOptimizer {
    private OllirResult ollirResult;
    private Map<Method, MethodDetails> methodInfoMap;

    private final Integer MAX_REGISTERS;

    public RegisterAllocationOptimizer(OllirResult ollirResult) {
        this.ollirResult = ollirResult;
        this.methodInfoMap = new HashMap<>();
        this.MAX_REGISTERS = Integer.parseInt(ollirResult.getConfig().get("registerAllocation"));
    }

    public void allocateRegisters() {
        buildCGFs();
        livenessAnalysis();
        buildInterferenceGraph();
        colorGraph();
        doAllocation();
    }

    private void buildCGFs() {
        ollirResult.getOllirClass().buildCFGs();
    }

    private void livenessAnalysis() {
        for (Method method : ollirResult.getOllirClass().getMethods()) {
            this.methodInfoMap.put(method, new MethodDetails(method));
            computeLiveness(method);
        }
    }

    private void buildInterferenceGraph() {
        for (Method method : ollirResult.getOllirClass().getMethods()) {
            methodInfoMap.get(method).buildInterferenceGraph();
        }
    }

    private void colorGraph() {
        var reports = ollirResult.getReports();
        for (Method method : ollirResult.getOllirClass().getMethods()) {
            methodInfoMap.get(method).applyColorGraph(MAX_REGISTERS, reports);
        }
    }

    private void computeLiveness(Method method) {
        MethodDetails methodInfo = methodInfoMap.get(method);
        for (Instruction instruction : method.getInstructions()) {
            InstructionDetails instructionInfo = new InstructionDetails();
            methodInfo.getInstructionInfoMap().put(instruction, instructionInfo);
        }

        Set<String> tmpIn = new HashSet<>();
        Set<String> tmpOut = new HashSet<>();
        Set<String> in = new HashSet<>();
        Set<String> out = new HashSet<>();

        computeDefAndUse(method, methodInfo);

        ArrayList<Instruction> invertedInstructions = new ArrayList<>(method.getInstructions());
        Collections.reverse(invertedInstructions);

        boolean equal;
        do {
            equal = true;

            for (Instruction instruction : invertedInstructions) {
                InstructionDetails instructionDetails = methodInfo.getInstructionInfoMap().get(instruction);
                in = instructionDetails.getLiveIn();
                out = instructionDetails.getLiveOut();
                Set<String> def = instructionDetails.getDefined();
                Set<String> use = instructionDetails.getUsed();

                tmpIn.clear();
                tmpIn.addAll(in);

                tmpOut.clear();
                tmpOut.addAll(out);

                for (Node successor : instruction.getSuccessors()) {
                    if (successor.getNodeType().equals(NodeType.END)) continue;
                    InstructionDetails successorInstructionInfo = methodInfo.getInstructionInfoMap().get(successor);
                    out.addAll(successorInstructionInfo.getLiveIn());
                }

                in.clear();
                in.addAll(use);
                Set<String> liveOutMinusDef = new HashSet<>(out);
                liveOutMinusDef.removeAll(def);
                in.addAll(liveOutMinusDef);

                if (!tmpIn.equals(in) || !tmpOut.equals(out)) {
                    equal = false;
                }
            }
        } while (!equal);
    }

    private void addDefAndUse(InstructionDetails instructionInfo, Instruction instruction) {
        Set<String> def = instructionInfo.getDefined();
        Set<String> use = instructionInfo.getUsed();

        switch (instruction.getInstType()) {
            case ASSIGN:
                def.add(((Operand) ((AssignInstruction) instruction).getDest()).getName());
                addDefAndUse(instructionInfo, ((AssignInstruction) instruction).getRhs());
                break;
            case CALL:
                for (Element operand : ((CallInstruction) instruction).getOperands()) {
                    if (operand instanceof Operand) use.add(((Operand) operand).getName());
                }
                break;
            case GOTO:
            case BRANCH:
                break;
            case RETURN:
                Type returnType = ((ReturnInstruction) instruction).getReturnType();
                Optional<Element> maybeOperand = ((ReturnInstruction) instruction).getOperand();

                if (returnType instanceof BuiltinType &&
                        ((BuiltinType) returnType).getKind() != BuiltinKind.VOID &&
                        maybeOperand.isPresent()) {

                    Element element = maybeOperand.get();
                    if (element instanceof Operand) {
                        use.add(((Operand) element).getName());
                    }
                }
                break;
            case PUTFIELD:
                break;
            case UNARYOPER:
                break;
            case BINARYOPER:
                break;
            case NOPER:
                if (((SingleOpInstruction) instruction).getSingleOperand() instanceof Operand)
                    use.add(((Operand) ((SingleOpInstruction) instruction).getSingleOperand()).getName());
                break;
        }
    }

    private void computeDefAndUse(Method method, MethodDetails methodInfo) {
        for (Instruction instruction : method.getInstructions()) {
            InstructionDetails instructionDetails = methodInfo.getInstructionInfoMap().get(instruction);
            addDefAndUse(instructionDetails, instruction);
        }
    }

    private void doAllocation() {
        for (Method method : ollirResult.getOllirClass().getMethods()) {
            MethodDetails methodDetails = methodInfoMap.get(method);
            methodDetails.allocateRegisters(MAX_REGISTERS);
            Map<String, Integer> regAlloc = methodDetails.getRegisterAssignments();

            Set<String> allVars = new HashSet<>();

            for (Instruction instruction : method.getInstructions()) {
                if (instruction instanceof AssignInstruction) {
                    Element dest = ((AssignInstruction) instruction).getDest();
                    if (dest instanceof Operand) {
                        String varName = ((Operand) dest).getName();
                        if (!varName.equals("this") && !varName.startsWith("$")) {
                            allVars.add(varName);
                        }
                    }
                }
            }

            for (String varName : method.getVarTable().keySet()) {
                if (!varName.equals("this") && !varName.startsWith("$")) {
                    allVars.add(varName);
                }
            }

            Map<String, Descriptor> newVarTable = new HashMap<>();
            int nextReg = 0;

            int minLocals = Math.max(allVars.size(), MAX_REGISTERS);

            for (String varName : allVars) {
                int reg = regAlloc.getOrDefault(varName, nextReg++);
                Descriptor descriptor = new Descriptor(VarScope.LOCAL, reg);
                newVarTable.put(varName, descriptor);
            }

            for (int i = allVars.size(); i < minLocals; i++) {
                String dummyVar = "_dummy" + i;
                Descriptor descriptor = new Descriptor(VarScope.LOCAL, nextReg++);
                newVarTable.put(dummyVar, descriptor);
            }

            method.getVarTable().clear();
            method.getVarTable().putAll(newVarTable);

            if (method.getParams().size() > 0 && method.getParams().get(0) instanceof Operand &&
                    ((Operand) method.getParams().get(0)).getName().equals("this")) {
                Descriptor thisDesc = new Descriptor(VarScope.PARAMETER, 0);
                method.getVarTable().put("this", thisDesc);
            }

            int maxLocal = 0;
            for (Descriptor desc : newVarTable.values()) {
                maxLocal = Math.max(maxLocal, desc.getVirtualReg() + 1);
            }
            method.getVarTable().put(".maxlocals", new Descriptor(VarScope.FIELD, maxLocal));
        }
    }
}
