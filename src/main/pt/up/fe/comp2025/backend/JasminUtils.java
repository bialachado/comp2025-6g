package pt.up.fe.comp2025.backend;

import org.specs.comp.ollir.AccessModifier;
import org.specs.comp.ollir.Descriptor;
import org.specs.comp.ollir.Method;
import org.specs.comp.ollir.inst.*;
import org.specs.comp.ollir.type.Type;
import pt.up.fe.comp.jmm.ollir.OllirResult;

import java.util.Map;

public class JasminUtils {

    private final OllirResult ollirResult;

    public JasminUtils(OllirResult ollirResult) {
        this.ollirResult = ollirResult;
    }

    public String getModifier(AccessModifier accessModifier) {
        return accessModifier != AccessModifier.DEFAULT ?
                accessModifier.name().toLowerCase() + " " :
                "";
    }

    public String getTypeDescriptor(Type type) {
        if (type == null) return "V"; // void

        if (type instanceof org.specs.comp.ollir.type.ArrayType) {
            org.specs.comp.ollir.type.ArrayType arrayType = (org.specs.comp.ollir.type.ArrayType) type;
            return "[" + getTypeDescriptor(arrayType.getElementType());
        }

        if (type instanceof org.specs.comp.ollir.type.ClassType) {
            org.specs.comp.ollir.type.ClassType classType = (org.specs.comp.ollir.type.ClassType) type;
            return "L" + classType.getName().replace('.', '/') + ";";
        }

        // Handle primitive types
        if (type instanceof org.specs.comp.ollir.type.BuiltinType) {
            org.specs.comp.ollir.type.BuiltinType builtinType = (org.specs.comp.ollir.type.BuiltinType) type;
            switch (builtinType.getKind()) {
                case INT32:
                    return "I";
                case BOOLEAN:
                    return "Z";
                case VOID:
                    return "V";
                default:
                    return "Ljava/lang/Object;"; // Default for unknown types
            }
        }

        return "Ljava/lang/Object;"; // Default fallback
    }

    // Overload for String type names
    public String getTypeDescriptor(String ollirType) {
        switch (ollirType) {
            case "i32":
                return "I";
            case "bool":
            case "boolean":
                return "Z";
            case "array.i32":
                return "[I";
            case "void":
                return "V";
            default:
                return "L" + ollirType.replace('.', '/') + ";";
        }
    }

    public int getNumLocals(Method method) {
        int maxReg = 0;
        Map<String, Descriptor> varTable = method.getVarTable();

        // Consider all variables
        for (Descriptor descriptor : varTable.values()) {
            maxReg = Math.max(maxReg, descriptor.getVirtualReg());
        }

        // Add 1 since regs are 0-based
        return maxReg + 1;
    }

    public int getMaxStack(Method method) {
        int maxStack = 1;
        for (Instruction instruction : method.getInstructions()) {
            int req = getInstructionStackRequirement(instruction);
            maxStack = Math.max(maxStack, req);
        }
        return maxStack;
    }

    // Compute the peak stack needed when executing this instruction
    private int getInstructionStackRequirement(Instruction instruction) {
        if (instruction instanceof BinaryOpInstruction) {
            // two operands loaded before op
            return 2;
        } else if (instruction instanceof SingleOpInstruction) {
            return 1;
        } else if (instruction instanceof AssignInstruction) {
            // requirement depends on RHS
            AssignInstruction assign = (AssignInstruction) instruction;
            return getInstructionStackRequirement(assign.getRhs());
        } else if (instruction instanceof ReturnInstruction) {
            // if returning a value, one slot
            ReturnInstruction ret = (ReturnInstruction) instruction;
            return ret.getOperand().isPresent() ? 1 : 0;
        } else if (instruction instanceof InvokeStaticInstruction inv) {
            // loads args
            return inv.getArguments().size();
        } else if (instruction instanceof InvokeVirtualInstruction inv) {
            // loads 'this' + args
            return inv.getArguments().size() + 1;
        } else if (instruction instanceof InvokeSpecialInstruction inv) {
            // loads 'this' + args
            return inv.getArguments().size() + 1;
        } else if (instruction instanceof ArrayLengthInstruction) {
            // loads arrayref
            return 1;
        } else if (instruction instanceof GetFieldInstruction) {
            // loads objectref
            return 1;
        } else if (instruction instanceof PutFieldInstruction) {
            // loads objectref + value
            return 2;
        } else if (instruction instanceof NewInstruction) {
            // loads argument for array size or none for object
            return instruction instanceof NewInstruction && ((NewInstruction) instruction).getArguments() != null
                    ? ((NewInstruction) instruction).getArguments().size() : 0;
        }
        return 0;
    }
}