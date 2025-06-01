package pt.up.fe.comp2025.backend;

import org.specs.comp.ollir.*;
import org.specs.comp.ollir.inst.*;
import org.specs.comp.ollir.type.Type;
import pt.up.fe.comp.jmm.ollir.OllirResult;

import java.util.List;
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
        int maxStack = 0;
        int currentStack = 0;

        List<Instruction> instructions = method.getInstructions();

        for (Instruction instruction : instructions) {
            int effect = getInstructionStackEffect(instruction);
            currentStack += effect;
            maxStack = Math.max(maxStack, currentStack);

            // Reset if instruction is a store or return (stack drops)
            if (instruction instanceof AssignInstruction ||
                    instruction instanceof ReturnInstruction) {
                currentStack = 0;
            }
        }

        return Math.max(maxStack, 1); // Ensure at least 1
    }

    private int getInstructionStackEffect(Instruction instruction) {
        if (instruction instanceof BinaryOpInstruction) {
            return 2; // loads 2, result replaces them with 1 value
        } else if (instruction instanceof SingleOpInstruction) {
            return 1; // pushes a single operand
        } else if (instruction instanceof AssignInstruction) {
            AssignInstruction assign = (AssignInstruction) instruction;
            return getInstructionStackEffect(assign.getRhs());
        } else if (instruction instanceof ReturnInstruction) {
            ReturnInstruction ret = (ReturnInstruction) instruction;
            if (!ret.getOperand().isPresent() || ret.getOperand().get().getType().toString().equalsIgnoreCase("void")) {
                return 0;
            } else {
                return 1;
            }
        } else if (instruction instanceof InvokeStaticInstruction) {
            InvokeStaticInstruction inv = (InvokeStaticInstruction) instruction;
            if (inv.getCaller() instanceof Operand && inv.getMethodName() instanceof LiteralElement) {
                Operand caller = (Operand) inv.getCaller();
                LiteralElement lit = (LiteralElement) inv.getMethodName();
                if (caller.getName().equals("io") && lit.getLiteral().equals("print")) {
                    return 1;
                }
            }
        }


        return 0;
    }
}
