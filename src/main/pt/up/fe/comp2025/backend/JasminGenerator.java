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
 * Generates Jasmin code from an OLLIR representation.
 * This class is responsible for converting OLLIR instructions and elements into Jasmin bytecode.
 */
public class JasminGenerator {

    private static final String NL = "\n";
    private static final String TAB = "   ";

    private final OllirResult ollirResult;

    List<Report> reports;

    String code;

    Method currentMethod;

    private final JasminUtils types;

    private int labelCounter = 0;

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
        generators.put(SingleOpCondInstruction.class, this::generateSingleOpCond);
        generators.put(GotoInstruction.class, this::generateGoto);
        generators.put(UnaryOpInstruction.class, this::generateUnaryOp);
    }

    private String apply(TreeNode node) {
        var code = new StringBuilder();

        code.append(generators.apply(node));

        return code.toString();
    }


    public List<Report> getReports() {
        return reports;
    }

    public String getNewLabel() {
        return "Label" + labelCounter++;
    }

    public String build() {
        if (code == null) {
            code = apply(ollirResult.getOllirClass());
        }

        return code;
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
            return "L" + classType.getName().replace('.', '/') + ";";
        } else if (type instanceof ArrayType arrayType) {
            return "[" + getDescriptor(arrayType.getElementType());
        } else {
            throw new RuntimeException("Unsupported type: " + type.getClass());
        }
    }

    private String generateUnaryOp(UnaryOpInstruction unaryOpInst) {
        var code = new StringBuilder();

        code.append(apply(unaryOpInst.getOperand()));

        String op = unaryOpInst.getOperation().getOpType().name().toLowerCase();

        switch (op) {
            case "neg":
                code.append("ineg").append(NL);
                break;

            case "not":
                String labelTrue = getNewLabel();
                String labelEnd = getNewLabel();

                code.append("ifeq ").append(labelTrue).append(NL);
                code.append("iconst_0").append(NL);
                code.append("goto ").append(labelEnd).append(NL);
                code.append(labelTrue).append(":").append(NL);
                code.append("iconst_1").append(NL);
                code.append(labelEnd).append(":").append(NL);
                break;

            case "notb":
                String labelTrueB = getNewLabel();
                String labelEndB = getNewLabel();
                code.append("ifeq ").append(labelTrueB).append(NL);
                code.append("iconst_0").append(NL);
                code.append("goto ").append(labelEndB).append(NL);
                code.append(labelTrueB).append(":").append(NL);
                code.append("iconst_1").append(NL);
                code.append(labelEndB).append(":").append(NL);
                break;

            default:
                throw new RuntimeException("Unary operation not supported: " + op);
        }

        return code.toString();
    }

    private String generateClassUnit(ClassUnit classUnit) {
        var code = new StringBuilder();

        var className = ollirResult.getOllirClass().getClassName();
        if (className == null || className.isEmpty()) {
            throw new RuntimeException("Class name is missing or invalid");
        }
        code.append(".class ").append(className).append(NL).append(NL);

        var superClass = ollirResult.getOllirClass().getSuperClass();
        var fullSuperClass = superClass != null ? superClass.replace('.', '/') : "java/lang/Object";
        code.append(".super ").append(fullSuperClass).append(NL);

        for (Field field : ollirResult.getOllirClass().getFields()) {
            code.append(".field ");
            if (field.isStaticField()) {
                code.append("static ");
            }
            switch (field.getFieldAccessModifier()) {
                case PUBLIC -> code.append("public ");
                case PRIVATE -> code.append("private ");
                case PROTECTED -> code.append("protected ");
            }
            code.append(field.getFieldName()).append(" ").append(getDescriptor(field.getFieldType())).append(NL);
        }

        var defaultConstructor = """
                ;default constructor
                .method public <init>()V
                    aload_0
                    invokespecial %s/<init>()V
                    return
                .end method
                """.formatted(fullSuperClass);
        code.append(defaultConstructor);

        for (var method : ollirResult.getOllirClass().getMethods()) {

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

        String methodName = method.getMethodName();
        String access = "";
        if (method.getMethodAccessModifier() == AccessModifier.PUBLIC) access += "public ";
        if (method.getMethodAccessModifier() == AccessModifier.PRIVATE) access += "private ";
        if (method.getMethodAccessModifier() == AccessModifier.PROTECTED) access += "protected ";
        if (method.isStaticMethod()) access += "static ";
        if (method.isFinalMethod()) access += "final ";

        String returnType = getDescriptor(method.getReturnType());
        String params = method.getParams().stream()
                .map(param -> getDescriptor(param.getType()))
                .collect(Collectors.joining());

        code.append(".method ")
                .append(access)
                .append(methodName)
                .append("(").append(params).append(")")
                .append(returnType)
                .append(NL);

        int locals = types.getNumLocals(method);

        int stack = types.getMaxStack(method) + 1;
        code.append(TAB).append(".limit stack ").append(stack).append(NL);
        code.append(TAB).append(".limit locals ").append(locals).append(NL);


        for (var inst : method.getInstructions()) {

            for (String label : method.getLabels(inst)) {
                code.append(label).append(":").append(NL);
            }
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

        var lhs = assign.getDest();
        if (lhs instanceof ArrayOperand arrayOperand && arrayOperand.getType() instanceof ArrayType) {

            code.append(generateOperand(arrayOperand));
            code.append(apply(arrayOperand.getIndexOperands().get(0)));

            code.append(apply(assign.getRhs()));

            Type arrayElementType = ((ArrayType) arrayOperand.getType()).getElementType();
            if (arrayElementType instanceof BuiltinType builtinType) {
                switch (builtinType.getKind()) {
                    case INT32, BOOLEAN:
                        code.append("iastore").append(NL);
                        break;
                    default:
                        throw new NotImplementedException("Unsupported array element type for store: " + builtinType.getKind());
                }
            } else if (arrayElementType instanceof ClassType) {
                code.append("aastore").append(NL);
            } else {
                throw new NotImplementedException("Unsupported array element type for store: " + arrayElementType.getClass());
            }
            return code.toString();
        }

        var rhsCode = apply(assign.getRhs());
        code.append(rhsCode);

        var lhsDest = assign.getDest();
        if (!(lhsDest instanceof Operand)) {
            throw new NotImplementedException(lhsDest.getClass());
        }
        Operand operand = (Operand) lhsDest;
        var descriptor = currentMethod.getVarTable().get(operand.getName());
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
                    throw new RuntimeException("Cannot assign to void type.");
                default:
                    throw new NotImplementedException(type);
            }
        } else {
            throw new NotImplementedException(type);
        }
        code.append(storeInstr).append(" ").append(descriptor.getVirtualReg()).append(NL);
        return code.toString();
    }

    private String generateGoto(GotoInstruction gotoInst) {
        return "goto " + gotoInst.getLabel() + NL;
    }

    private String generateGetField(GetFieldInstruction getField) {
        var code = new StringBuilder();

        var objectRef = getField.getObject();
        code.append(apply(objectRef));

        var fieldOperand = getField.getField();
        String fieldName = ((Operand) fieldOperand).getName();
        String descriptor = getDescriptor(fieldOperand.getType());

        String className;
        Type objType = objectRef.getType();
        if (objType instanceof ClassType) {
            className = ((ClassType) objType).getName().replace('.', '/');
        } else {
            throw new RuntimeException("Unsupported object type for getfield: " + objType);
        }

        code.append("getfield ")
                .append(className).append("/")
                .append(fieldName).append(" ")
                .append(descriptor).append(NL);

        return code.toString();
    }


    private String generateSingleOp(SingleOpInstruction singleOp) {
        return apply(singleOp.getSingleOperand());
    }

    private String generateSingleOpCond(SingleOpCondInstruction singleOpCond) {
        var code = new StringBuilder();
        code.append(apply(singleOpCond.getCondition()));
        code.append("ifne ").append(singleOpCond.getLabel()).append(NL);
        return code.toString();
    }


    private String generateLiteral(LiteralElement literal) {
        var type = literal.getType();
        if (type instanceof BuiltinType) {
            switch (((BuiltinType) type).getKind()) {
                case INT32:
                case BOOLEAN: {
                    int value = Integer.parseInt(literal.getLiteral());
                    if (value >= -1 && value <= 5) {
                        switch (value) {
                            case -1:
                                return "iconst_m1" + NL;
                            case 0:
                                return "iconst_0" + NL;
                            case 1:
                                return "iconst_1" + NL;
                            case 2:
                                return "iconst_2" + NL;
                            case 3:
                                return "iconst_3" + NL;
                            case 4:
                                return "iconst_4" + NL;
                            case 5:
                                return "iconst_5" + NL;
                        }
                    }
                    if (value >= -128 && value <= 127) {
                        return "bipush " + value + NL;
                    }
                    return "ldc " + value + NL;
                }
                default:
                    throw new NotImplementedException(type);
            }
        }
        throw new NotImplementedException(type);
    }


    private String generateOperand(Operand operand) {
        var descriptor = currentMethod.getVarTable().get(operand.getName());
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
        return loadInstr + " " + descriptor.getVirtualReg() + NL;
    }

    private String generateBinaryOp(BinaryOpInstruction binaryOp) {
        var code = new StringBuilder();
        code.append(apply(binaryOp.getLeftOperand()));
        code.append(apply(binaryOp.getRightOperand()));
        var type = binaryOp.getLeftOperand().getType();

        String typePrefix = "i";
        if (!(type instanceof BuiltinType)) {
            throw new NotImplementedException("Unsupported type for binary operation: " + type);
        }

        String op = switch (binaryOp.getOperation().getOpType()) {
            case ADD -> "add";
            case MUL -> "mul";
            case AND -> "and";
            case LTH -> "lt";
            case GTE -> "ge";
            case EQ -> "eq";
            case NEQ -> "ne";
            case LTE -> "le";
            case GTH -> "gt";
            case SUB -> "sub";
            case DIV -> "div";
            default -> throw new NotImplementedException(binaryOp.getOperation().getOpType());
        };

        if (List.of("lt", "ge", "eq", "ne", "le", "gt").contains(op)) {
            String trueLabel = getNewLabel();
            String endLabel = getNewLabel();

            code.append("if_icmp").append(op).append(" ").append(trueLabel).append(NL);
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

        code.append(apply(putField.getObject()));

        code.append(apply(putField.getValue()));

        var fieldOperand = putField.getField();
        String fieldName = ((Operand) fieldOperand).getName();
        String descriptor = getDescriptor(fieldOperand.getType());

        String className;
        Type objType = putField.getObject().getType();
        if (objType instanceof ClassType) {
            className = ((ClassType) objType).getName().replace('.', '/');
        } else {
            throw new RuntimeException("Unsupported object type for putfield: " + objType);
        }

        code.append("putfield ")
                .append(className).append("/")
                .append(fieldName).append(" ")
                .append(descriptor).append(NL);

        return code.toString();
    }

    private String generateNew(NewInstruction newInst) {

        Element callerElement = newInst.getCaller();
        StringBuilder code = new StringBuilder();

        if (callerElement.getType() instanceof ArrayType arrayType) {

            if (newInst.getArguments() == null || newInst.getArguments().isEmpty()) {
                throw new RuntimeException("New array instruction must have a size argument.");
            }
            code.append(apply(newInst.getArguments().get(0)));

            Type arrayElementType = arrayType.getElementType();
            if (arrayElementType instanceof BuiltinType builtinType) {
                switch (builtinType.getKind()) {
                    case INT32:
                        code.append("newarray int").append(NL);
                        break;
                    case BOOLEAN:
                        code.append("newarray byte").append(NL);
                        break;
                    default:
                        throw new NotImplementedException("Unsupported element type for newarray: " + builtinType.getKind());
                }
            } else if (arrayElementType instanceof ClassType) {
                code.append("anewarray ").append(((ClassType) arrayElementType).getName().replace('.', '/')).append(NL);
            } else {
                throw new NotImplementedException("Unsupported element type for newarray: " + arrayElementType.getClass());
            }

        } else if (callerElement.getType() instanceof ClassType classType) {
            String className = classType.getName();
            code.append("new ").append(className.replace('.', '/')).append(NL);
            code.append("dup").append(NL);
        } else {
            throw new RuntimeException("Unknown NewInstruction type or invalid caller type: " + callerElement.getType().getClass());
        }
        return code.toString();
    }


    private String generateOpCond(OpCondInstruction opCond) {
        var code = new StringBuilder();
        OpInstruction condition = opCond.getCondition();

        for (Element operand : condition.getOperands()) {
            code.append(apply(operand));
        }

        String jasminOp = "";
        switch (condition.getOperation().getOpType()) {
            case LTH:
                jasminOp = "lt";
                break;
            case LTE:
                jasminOp = "le";
                break;
            case GTH:
                jasminOp = "gt";
                break;
            case GTE:
                jasminOp = "ge";
                break;
            case EQ:
                jasminOp = "eq";
                break;
            case NEQ:
                jasminOp = "ne";
                break;
            default:
                throw new NotImplementedException("Unsupported conditional operator for OpCondInstruction: " + condition.getOperation().getOpType());
        }

        String targetLabel = opCond.getLabel();

        code.append("if_icmp").append(jasminOp).append(" ").append(targetLabel).append(NL);
        return code.toString();
    }

    private String generateInvokeVirtual(InvokeVirtualInstruction invokeVirtual) {
        var code = new StringBuilder();

        code.append(apply(invokeVirtual.getCaller()));

        for (Element arg : invokeVirtual.getArguments()) {
            code.append(apply(arg));
        }

        String className;
        Type callerType = invokeVirtual.getCaller().getType();
        if (callerType instanceof ClassType) {
            className = ((ClassType) callerType).getName().replace('.', '/');
        } else if (callerType instanceof ArrayType) {
            className = "java/lang/Object";
        } else {
            throw new RuntimeException("Unsupported caller type for invokeVirtual: " + callerType.getClass());
        }

        String methodName = ((LiteralElement) invokeVirtual.getMethodName()).getLiteral();

        StringBuilder descriptor = new StringBuilder("(");
        for (Element arg : invokeVirtual.getArguments()) {
            descriptor.append(getDescriptor(arg.getType()));
        }
        descriptor.append(")");
        descriptor.append(getDescriptor(invokeVirtual.getReturnType()));

        code.append("invokevirtual ")
                .append(className)
                .append("/")
                .append(methodName)
                .append(descriptor)
                .append(NL);
        return code.toString();
    }


    private String generateArrayLength(ArrayLengthInstruction arrayLength) {
        var code = new StringBuilder();
        code.append(apply(arrayLength.getCaller()));
        code.append("arraylength").append(NL);
        return code.toString();
    }

    private String generateInvokeStatic(InvokeStaticInstruction invokeStatic) {
        var code = new StringBuilder();

        for (Element arg : invokeStatic.getArguments()) {
            code.append(apply(arg));
        }

        Element callerElem = invokeStatic.getCaller();
        String className;
        if (callerElem instanceof Operand) {
            className = ((Operand) callerElem).getName().replace('.', '/');
        } else if (callerElem instanceof LiteralElement) {
            className = ((LiteralElement) callerElem).getLiteral().replace('.', '/');
        } else {
            throw new RuntimeException(
                    "Unsupported element type for invokeStatic caller: " + callerElem.getClass());
        }
        String methodName = ((LiteralElement) invokeStatic.getMethodName()).getLiteral();

        StringBuilder descriptor = new StringBuilder("(");
        for (Element arg : invokeStatic.getArguments()) {
            descriptor.append(getDescriptor(arg.getType()));
        }
        descriptor.append(")");
        descriptor.append(getDescriptor(invokeStatic.getReturnType()));

        code.append("invokestatic ")
                .append(className)
                .append("/")
                .append(methodName)
                .append(descriptor)
                .append(NL);

        return code.toString();
    }

    private String generateInvokeSpecial(Instruction instruction) {
        InvokeSpecialInstruction invokeInstr = (InvokeSpecialInstruction) instruction;
        StringBuilder jasmin = new StringBuilder();

        jasmin.append(apply(invokeInstr.getCaller()));

        for (Element arg : invokeInstr.getArguments()) {
            jasmin.append(apply(arg));
        }

        String className;

        if (invokeInstr.getSuperClass().isPresent()) {
            className = invokeInstr.getSuperClass().get().replace('.', '/');
        } else {
            Type objType = invokeInstr.getCaller().getType();
            if (objType instanceof ClassType) {
                className = ((ClassType) objType).getName().replace('.', '/');
            } else {
                throw new RuntimeException("Unsupported caller type for invokeSpecial: " + objType);
            }
        }

        String methodName = ((LiteralElement) invokeInstr.getMethodName()).getLiteral();

        StringBuilder desc = new StringBuilder("(");
        for (Element arg : invokeInstr.getArguments()) {
            desc.append(getDescriptor(arg.getType()));
        }
        desc.append(")");
        desc.append(getDescriptor(invokeInstr.getReturnType()));

        jasmin.append("invokespecial ")
                .append(className)
                .append("/")
                .append(methodName)
                .append(desc)
                .append("\n");

        return jasmin.toString();
    }
}
