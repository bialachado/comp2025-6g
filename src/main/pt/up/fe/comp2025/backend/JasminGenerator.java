package pt.up.fe.comp2025.backend;

import org.specs.comp.ollir.*;
import org.specs.comp.ollir.inst.*;
import org.specs.comp.ollir.tree.TreeNode;
import org.specs.comp.ollir.type.ArrayType;
import org.specs.comp.ollir.type.BuiltinType;
import org.specs.comp.ollir.type.ClassType;
import org.specs.comp.ollir.type.Type;
import pt.up.fe.comp.jmm.ollir.OllirResult;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.specs.util.classmap.FunctionClassMap;
import pt.up.fe.specs.util.exceptions.NotImplementedException;
import pt.up.fe.specs.util.utilities.StringLines;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;


/**
 * Generates Jasmin code from an OllirResult.
 * <p>
 * One JasminGenerator instance per OllirResult.
 */
public class JasminGenerator {

    private static final String NL = "\n";
    private static final String TAB = "   ";

    private final OllirResult ollirResult;

    List<Report> reports;

    String code;

    Method currentMethod;

    private final JasminUtils types;

    private final FunctionClassMap<TreeNode, String> generators;

    public JasminGenerator(OllirResult ollirResult) {
        this.ollirResult = ollirResult;

        reports = new ArrayList<>();
        code = null;
        currentMethod = null;

        types = new JasminUtils(ollirResult);

        this.generators = new FunctionClassMap<>();
        generators.put(ClassUnit.class, this::generateClassUnit);
        generators.put(Method.class, this::generateMethod);
        generators.put(AssignInstruction.class, this::generateAssign);
        generators.put(SingleOpInstruction.class, this::generateSingleOp);
        generators.put(LiteralElement.class, this::generateLiteral);
        generators.put(Operand.class, this::generateOperand);
        generators.put(BinaryOpInstruction.class, this::generateBinaryOp);
        generators.put(ReturnInstruction.class, this::generateReturn);
        generators.put(PutFieldInstruction.class, this::generatePutField);
        generators.put(NewInstruction.class, this::generateNew);
        generators.put(OpCondInstruction.class, this::generateOpCond);
        generators.put(InvokeVirtualInstruction.class, this::generateInvokeVirtual);
        generators.put(ArrayLengthInstruction.class, this::generateArrayLength);
        generators.put(InvokeStaticInstruction.class, this::generateInvokeStatic);
        generators.put(GetFieldInstruction.class, this::generateGetField);
        generators.put(InvokeSpecialInstruction.class, this::generateInvokeSpecial);
    }

    private String apply(TreeNode node) {
        var code = new StringBuilder();

        // Print the corresponding OLLIR code as a comment
        //code.append("; ").append(node).append(NL);

        code.append(generators.apply(node));

        return code.toString();
    }


    public List<Report> getReports() {
        return reports;
    }

    public String build() {

        // This way, build is idempotent
        if (code == null) {
            code = apply(ollirResult.getOllirClass());
        }

        return code;
    }

    private String loadElement(Element elem) {
        if (elem instanceof LiteralElement literal) {
            return "ldc " + literal.getLiteral() + "\n";
        } else if (elem instanceof Operand operand) {
            int varIndex = getVarIndex(operand.getName());
            Type type = operand.getType();

            if (type instanceof BuiltinType builtinType) {
                switch (builtinType.getKind()) {
                    case INT32:
                        return "iload " + varIndex + "\n";
                    case BOOLEAN:
                        return "iload " + varIndex + "\n";
                    default:
                        throw new RuntimeException("Unsupported BuiltinType in loadElement: " + builtinType.getKind());
                }
            } else if (type instanceof ClassType || type instanceof ArrayType) {
                return "aload " + varIndex + "\n";
            } else {
                throw new RuntimeException("Unsupported type in loadElement: " + type);
            }
        }
        throw new RuntimeException("Unsupported element type: " + elem.getClass());
    }


    private String getDescriptor(Type type) {
        if (type instanceof BuiltinType builtinType) {
            switch (builtinType.getKind()) {
                case INT32:
                    return "I";
                case BOOLEAN:
                    return "Z";
                case VOID:
                    return "V";
                case STRING:
                    return "Ljava/lang/String;";
                default:
                    throw new RuntimeException("Unsupported BuiltinType kind: " + builtinType.getKind());
            }
        } else if (type instanceof ClassType classType) {
            return "L" + classType.getName() + ";";
        } else if (type instanceof ArrayType arrayType) {
            // Here we assume int arrays, but you can extend this if needed
            return "[" + getDescriptor(arrayType.getElementType());
        } else {
            throw new RuntimeException("Unsupported type: " + type.getClass());
        }
    }

    private int getVarIndex(String varName) {
        if (currentMethod == null) {
            throw new RuntimeException("Current method is not set");
        }

        // Usa a varTable, que é Map<String, Operand>
        var reg = currentMethod.getVarTable().get(varName);
        if (reg != null) {
            return reg.getVirtualReg();
        }

        throw new RuntimeException("Variable not found: " + varName);
    }


    private String generateClassUnit(ClassUnit classUnit) {

        var code = new StringBuilder();

        // generate class name
        var className = ollirResult.getOllirClass().getClassName();
        code.append(".class ").append(className).append(NL).append(NL);

        var fullSuperClass = "java/lang/Object";

        code.append(".super ").append(fullSuperClass).append(NL);

        // generate a single constructor method
        var defaultConstructor = """
                ;default constructor
                .method public <init>()V
                    aload_0
                    invokespecial %s/<init>()V
                    return
                .end method
                """.formatted(fullSuperClass);
        code.append(defaultConstructor);

        // generate code for all other methods
        for (var method : ollirResult.getOllirClass().getMethods()) {

            // Ignore constructor, since there is always one constructor
            // that receives no arguments, and has been already added
            // previously
            if (method.isConstructMethod()) {
                continue;
            }

            code.append(apply(method));
        }

        return code.toString();
    }


    private String generateMethod(Method method) {
        currentMethod = method;
        var code = new StringBuilder();

        // Gerar cabeçalho do método
        String methodName = method.getMethodName();
        String access = "public"; // ou detectar se é static, etc.
        String returnType = types.getTypeDescriptor(method.getReturnType());
        String params = method.getParams().stream()
                .map(param -> types.getTypeDescriptor(param.getType()))
                .collect(Collectors.joining());

        boolean isStatic = method.isStaticMethod(); // ou outro flag seu
        String staticPrefix = isStatic ? " static" : "";

        code.append(".method ")
                .append(access)
                .append(staticPrefix)
                .append(" ")
                .append(methodName)
                .append("(").append(params).append(")")
                .append(returnType)
                .append(NL);

        // Gerar limites
        int locals = types.getNumLocals(method);
        int stack = types.getMaxStack(method);
        code.append(TAB).append(".limit stack ").append(stack).append(NL);
        code.append(TAB).append(".limit locals ").append(locals).append(NL);

        // Gerar instruções
        for (var inst : method.getInstructions()) {
            var instCode = StringLines.getLines(apply(inst)).stream()
                    .collect(Collectors.joining(NL + TAB, TAB, NL));
            code.append(instCode);
        }

        code.append(".end method").append(NL);
        currentMethod = null;
        return code.toString();
    }


    private String generateAssign(AssignInstruction assign) {
        var code = new StringBuilder();
        code.append(apply(assign.getRhs()));
        var lhs = assign.getDest();
        if (!(lhs instanceof Operand)) {
            throw new NotImplementedException(lhs.getClass());
        }
        Operand operand = (Operand) lhs;
        var reg = currentMethod.getVarTable().get(operand.getName());
        var type = operand.getType();
        String storeInstr;
        if (type instanceof ArrayType || type instanceof ClassType) {
            storeInstr = "astore";
        } else if (type instanceof BuiltinType) {
            switch (((BuiltinType) type).getKind()) {
                case INT32:
                case BOOLEAN:
                    storeInstr = "istore";
                    break;
                case VOID:
                    storeInstr = "return";
                    break;
                default:
                    throw new NotImplementedException(type);
            }
        } else {
            throw new NotImplementedException(type);
        }
        code.append(storeInstr).append(" ").append(reg.getVirtualReg()).append(NL);
        return code.toString();
    }

    private String generateGetField(GetFieldInstruction getField) {
        var code = new StringBuilder();

        // Operand 0: the object reference
        var objectRef = (Operand) getField.getOperands().get(0);
        code.append(apply(objectRef));

        // Operand 1: the field
        var fieldOperand = (Operand) getField.getOperands().get(1);
        String fieldName = fieldOperand.getName();
        String descriptor = types.getTypeDescriptor(fieldOperand.getType());

        // Get the class name from the class unit
        String className = ollirResult.getOllirClass().getClassName();

        // Emit getfield instruction
        code.append("getfield ")
                .append(className).append("/")
                .append(fieldName).append(" ")
                .append(descriptor).append(NL);

        return code.toString();
    }


    private String generateSingleOp(SingleOpInstruction singleOp) {
        return apply(singleOp.getSingleOperand());
    }

    private String generateLiteral(LiteralElement literal) {
        var type = literal.getType();
        if (type instanceof BuiltinType) {
            switch (((BuiltinType) type).getKind()) {
                case INT32:
                case BOOLEAN:
                    return "ldc " + literal.getLiteral() + NL;
                default:
                    throw new NotImplementedException(type);
            }
        }
        throw new NotImplementedException(type);
    }

    private String generateOperand(Operand operand) {
        var reg = currentMethod.getVarTable().get(operand.getName());
        var type = operand.getType();
        String loadInstr;
        if (type instanceof ArrayType || type instanceof ClassType) {
            loadInstr = "aload";
        } else if (type instanceof BuiltinType) {
            switch (((BuiltinType) type).getKind()) {
                case INT32:
                case BOOLEAN:
                    loadInstr = "iload";
                    break;
                default:
                    throw new NotImplementedException(type);
            }
        } else {
            throw new NotImplementedException(type);
        }
        return loadInstr + " " + reg.getVirtualReg() + NL;
    }

    private String generateBinaryOp(BinaryOpInstruction binaryOp) {
        var code = new StringBuilder();
        code.append(apply(binaryOp.getLeftOperand()));
        code.append(apply(binaryOp.getRightOperand()));
        var type = binaryOp.getLeftOperand().getType();
        String typePrefix = switch (((BuiltinType) type).getKind()) {
            case INT32, BOOLEAN -> "i";
            default -> throw new NotImplementedException(type);
        };
        String op = switch (binaryOp.getOperation().getOpType()) {
            case ADD -> "add";
            case MUL -> "mul";
            case AND -> "and";
            case LTH -> "lt";
            case GTE -> "ge";
            case SUB -> "sub";
            case DIV -> "div";
            default -> throw new NotImplementedException(binaryOp.getOperation().getOpType());
        };
        if (op.equals("lt") || op.equals("ge")) {
            String trueLabel = op.toUpperCase() + "_TRUE_" + System.identityHashCode(binaryOp);
            String endLabel = op.toUpperCase() + "_END_" + System.identityHashCode(binaryOp);
            code.append("if_icmp" + op).append(" ").append(trueLabel).append(NL);
            code.append("iconst_0").append(NL);
            code.append("goto ").append(endLabel).append(NL);
            code.append(trueLabel).append(":").append(NL);
            code.append("iconst_1").append(NL);
            code.append(endLabel).append(":").append(NL);
        } else if (op.equals("and")) {
            code.append("iand").append(NL);
        } else {
            code.append(typePrefix).append(op).append(NL);
        }
        return code.toString();
    }

    private String generateReturn(ReturnInstruction returnInst) {
        var code = new StringBuilder();
        var exprOpt = returnInst.getOperand();
        if (exprOpt.isPresent()) {
            var expr = exprOpt.get();
            code.append(apply(expr));
            var type = expr.getType();
            if (type instanceof ArrayType || type instanceof ClassType) {
                code.append("areturn").append(NL);
            } else if (type instanceof BuiltinType) {
                switch (((BuiltinType) type).getKind()) {
                    case INT32:
                    case BOOLEAN:
                        code.append("ireturn").append(NL);
                        break;
                    case VOID:
                        code.append("return").append(NL);
                        break;
                    default:
                        throw new NotImplementedException(type);
                }
            } else {
                throw new NotImplementedException(type);
            }
        } else {
            code.append("return").append(NL);
        }
        return code.toString();
    }

    private String generatePutField(PutFieldInstruction putField) {
        var code = new StringBuilder();

        // Operand 0: object reference (e.g., "this")
        var objectRef = (Operand) putField.getOperands().get(0);
        code.append(apply(objectRef));

        // Operand 1: value to store
        var value = (Operand) putField.getOperands().get(1);
        code.append(apply(value));

        // Get field name and descriptor
        String fieldName = value.getName();
        String descriptor = types.getTypeDescriptor(value.getType());

        // Get the class name from the class unit
        String className = ollirResult.getOllirClass().getClassName();

        // Generate the putfield instruction
        code.append("putfield ")
                .append(className).append("/")
                .append(fieldName).append(" ")
                .append(descriptor).append(NL);

        return code.toString();
    }

    private String generateNew(NewInstruction newInst) {
        Element elem = newInst.getOperands().get(0);
        String className;
        if (elem instanceof Operand op) {
            className = op.getName();
        } else if (elem instanceof LiteralElement lit) {
            className = lit.getLiteral();
        } else {
            throw new RuntimeException("Unexpected element type");
        }
        return "new " + className + NL;
    }

    private String elementToString(Element elem) {
        if (elem instanceof Operand) {
            return ((Operand) elem).getName();
        } else if (elem instanceof LiteralElement) {
            return ((LiteralElement) elem).getLiteral();
        } else {
            throw new RuntimeException("Unsupported Element type: " + elem.getClass());
        }
    }

    private String generateOpCond(OpCondInstruction opCond) {
        var code = new StringBuilder();
        code.append(apply(opCond.getOperands().get(0)));
        code.append(apply(opCond.getOperands().get(1)));
        code.append("if_icmp" + opCond.getCondition().toString().toLowerCase()).append(NL);
        return code.toString();
    }

    private String generateInvokeVirtual(InvokeVirtualInstruction invokeVirtual) {
        var code = new StringBuilder();
        // Try getOperands().get(0) for the first operand
        code.append(apply(invokeVirtual.getOperands().get(0)));
        code.append("invokevirtual ").append(invokeVirtual.getMethodName()).append(NL);
        return code.toString();
    }


    private String generateArrayLength(ArrayLengthInstruction arrayLength) {
        return "arraylength" + NL;
    }

    private String generateInvokeStatic(InvokeStaticInstruction invokeStatic) {
        return "invokestatic " + invokeStatic.getMethodName() + NL;
    }

    private String generateInvokeSpecial(Instruction instruction) {
        InvokeSpecialInstruction invokeInstr = (InvokeSpecialInstruction) instruction;
        StringBuilder jasmin = new StringBuilder();

        // Load the object on which the method is invoked
        Operand objOperand = (Operand) invokeInstr.getOperands().get(0);
        jasmin.append(loadElement(objOperand));

        // Load the arguments (if any)
        List<Element> args = invokeInstr.getOperands().subList(1, invokeInstr.getOperands().size());
        for (Element arg : args) {
            jasmin.append(loadElement(arg));
        }

        // Get the class name of the object
        Type objType = objOperand.getType();
        String className;
        if (objType instanceof ClassType) {
            className = ((ClassType) objType).getName();
        } else {
            className = "UnknownClass";
        }

        // Extract method name from Element
        Element methodNameElem = invokeInstr.getMethodName();
        String methodName;
        if (methodNameElem instanceof Operand operand) {
            methodName = operand.getName();
        } else if (methodNameElem instanceof LiteralElement literal) {
            methodName = literal.getLiteral();
        } else {
            throw new RuntimeException("Unsupported Element type for method name: " + methodNameElem.getClass());
        }

        // Build the method descriptor
        StringBuilder desc = new StringBuilder("(");
        for (Element arg : args) {
            Type argType;
            if (arg instanceof Operand operand) {
                argType = operand.getType();
            } else if (arg instanceof LiteralElement literal) {
                argType = literal.getType();
            } else {
                throw new RuntimeException("Unsupported Element type for argument: " + arg.getClass());
            }
            desc.append(getDescriptor(argType));
        }
        desc.append(")");

        // Use the return type of the instruction, or void if null
        Type returnType = invokeInstr.getReturnType();
        if (returnType == null) {
            desc.append("V");
        } else {
            desc.append(getDescriptor(returnType));
        }

        // Compose invokespecial instruction properly (no spaces)
        jasmin.append("invokespecial ")
                .append(className)
                .append("/")
                .append(methodName)
                .append(desc)
                .append("\n");

        return jasmin.toString();
    }
}
