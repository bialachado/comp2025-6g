package pt.up.fe.comp2025.optimization;

import org.specs.comp.ollir.*;
import org.specs.comp.ollir.inst.*;
import org.specs.comp.ollir.type.BuiltinKind;
import org.specs.comp.ollir.type.BuiltinType;
import org.specs.comp.ollir.type.Type;
import pt.up.fe.comp.jmm.ollir.OllirResult;

import java.util.*;

public class RegisterAllocationOpt {
    private OllirResult ollirResult;
    private Map<Method, MethodInfo> methodInfoMap;

    private final Integer MAX_REGISTERS;

    public RegisterAllocationOpt(OllirResult ollirResult) {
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
            this.methodInfoMap.put(method, new MethodInfo(method));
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
            methodInfoMap.get(method).computeColorGraph(MAX_REGISTERS, reports);
        }
    }

    private void computeLiveness(Method method) {
        MethodInfo methodInfo = methodInfoMap.get(method);
        for (Instruction instruction : method.getInstructions()) {
            InstructionInfo instructionInfo = new InstructionInfo();
            methodInfo.getInstructionInfoMap().put(instruction, instructionInfo);
        }

        Set<String> tmpIn = new HashSet<>(); // LiveIn'
        Set<String> tmpOut = new HashSet<>(); // LiveOut'
        Set<String> in = new HashSet<>(); // LiveIn
        Set<String> out = new HashSet<>(); // LiveOut

        computeDefAndUse(method, methodInfo);

        ArrayList<Instruction> invertedInstructions = new ArrayList<>(method.getInstructions());
        Collections.reverse(invertedInstructions);

        boolean equal;
        do {
            equal = true;

            // Faster convergence by iterating over the instructions in reverse order
            // And by calculating the LiveOut first
            for (Instruction instruction : invertedInstructions) {
                InstructionInfo instructionInfo = methodInfo.getInstructionInfoMap().get(instruction);
                in = instructionInfo.getIn(); // LiveIn
                out = instructionInfo.getOut(); // LiveOut
                Set<String> def = instructionInfo.getDef();
                Set<String> use = instructionInfo.getUse();

                // LiveIn' = LiveIn
                tmpIn.clear();
                tmpIn.addAll(in);

                // LiveOut' = LiveOut
                tmpOut.clear();
                tmpOut.addAll(out);

                // LiveOut = U (s in succs) LiveIn(s)
                for (Node successor : instruction.getSuccessors()) {
                    if (successor.getNodeType().equals(NodeType.END)) continue;
                    InstructionInfo successorInstructionInfo = methodInfo.getInstructionInfoMap().get(successor);
                    out.addAll(successorInstructionInfo.getIn());
                }

                // LiveIn = Use U (LiveOut - Def)
                in.clear();
                in.addAll(use);
                Set<String> liveOutMinusDef = new HashSet<>(out);
                liveOutMinusDef.removeAll(def);
                in.addAll(liveOutMinusDef);

                // Check if the sets have changed
                if (!tmpIn.equals(in) || !tmpOut.equals(out)) {
                    equal = false;
                }
            }
        } while (!equal);
    }

    private void addDefAndUse(InstructionInfo instructionInfo, Instruction instruction) {
        Set<String> def = instructionInfo.getDef();
        Set<String> use = instructionInfo.getUse();

        switch (instruction.getInstType()) {
            case ASSIGN:
                def.add(((Operand) ((AssignInstruction) instruction).getDest()).getName());
                addDefAndUse(instructionInfo, ((AssignInstruction) instruction).getRhs());
                break;
            case CALL:
                for (Element operand : ((CallInstruction) instruction).getOperands()) {
                    if (operand instanceof Operand) use.add(((Operand) operand).getName());
                    // TODO: ArrayOperand
//                    if(operand instanceof ArrayOperand)

                }
                break;
            case GOTO:
                break;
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

    private void computeDefAndUse(Method method, MethodInfo methodInfo) {
        for (Instruction instruction : method.getInstructions()) {
            InstructionInfo instructionInfo = methodInfo.getInstructionInfoMap().get(instruction);

            addDefAndUse(instructionInfo, instruction);
        }
    }

    private void doAllocation() {
        for (Method method : ollirResult.getOllirClass().getMethods()) {
            MethodInfo methodInfo = methodInfoMap.get(method);
            methodInfo.allocateRegisters(MAX_REGISTERS);
            Map<String, Integer> regAlloc = methodInfo.getRegisterAllocation();

            Map<String, Descriptor> newVarTable = new HashMap<>();
            for (Map.Entry<String, Integer> entry : regAlloc.entrySet()) {
                String varName = entry.getKey();
                int virtualReg = entry.getValue();
                // Create a descriptor with type i32
                Type type = new BuiltinType(BuiltinKind.INT32);
                Descriptor descriptor = new Descriptor(VarScope.LOCAL, virtualReg);
                newVarTable.put(varName, descriptor);
            }

            method.getVarTable().clear();
            method.getVarTable().putAll(newVarTable);
        }
    }
}
