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

        // Print the corresponding OLLIR code as a comment (optional, for debugging)
        //code.append("; ").append(node).append(NL);

        code.append(generators.apply(node));

        return code.toString();
    }


    public List<Report> getReports() {
        return reports;
    }

    public String getNewLabel() {
        // Generate a new label with a unique identifier
        return "Label" + labelCounter++;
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
                    case BOOLEAN: // Booleans are treated as ints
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
            // Replace dots with slashes for Jasmin class names
            return "L" + classType.getName().replace('.', '/') + ";";
        } else if (type instanceof ArrayType arrayType) {
            // Get descriptor for element type and prepend '['
            return "[" + getDescriptor(arrayType.getElementType());
        } else {
            throw new RuntimeException("Unsupported type: " + type.getClass());
        }
    }

    private String generateUnaryOp(UnaryOpInstruction unaryOpInst) {
        var code = new StringBuilder();

        // Generate code for the operand first
        code.append(apply(unaryOpInst.getOperand())); // Confirmed by your UnaryOpInstruction.java

        // Determine the unary operation
        String op = unaryOpInst.getOperation().getOpType().name().toLowerCase();

        switch (op) {
            case "neg":  // Numeric negation (for int)
                code.append("ineg").append(NL);
                break;

            case "not":  // Logical not (for boolean)
                // If value is 0 (false), jump to true label (result 1)
                // If value is 1 (true), continue to false (result 0)
                String labelTrue = getNewLabel();
                String labelEnd = getNewLabel();

                code.append("ifeq ").append(labelTrue).append(NL); // if operand is 0 (false), jump to labelTrue
                code.append("iconst_0").append(NL); // else (operand was true), push 0 (false)
                code.append("goto ").append(labelEnd).append(NL);
                code.append(labelTrue).append(":").append(NL); // If jumped here, operand was false
                code.append("iconst_1").append(NL); // Push 1 (true)
                code.append(labelEnd).append(":").append(NL);
                break;

            case "notb":  // Bitwise NOT (for int)
                // XOR operand with -1
                code.append("ldc -1").append(NL); // Push -1
                code.append("ixor").append(NL); // XOR with operand
                break;

            default:
                throw new RuntimeException("Unary operation not supported: " + op);
        }

        return code.toString();
    }


    private int getVarIndex(String varName) {
        if (currentMethod == null) {
            throw new RuntimeException("Current method is not set");
        }

        // Use the varTable, which is Map<String, Descriptor>
        var descriptor = currentMethod.getVarTable().get(varName);
        if (descriptor != null) {
            return descriptor.getVirtualReg();
        }

        throw new RuntimeException("Variable not found: " + varName);
    }


    private String generateClassUnit(ClassUnit classUnit) {

        var code = new StringBuilder();

        // generate class name
        var className = ollirResult.getOllirClass().getClassName();
        code.append(".class ").append(className).append(NL).append(NL);

        // Get super class name, default to java/lang/Object if not specified
        var superClass = ollirResult.getOllirClass().getSuperClass();
        var fullSuperClass = superClass != null ? superClass.replace('.', '/') : "java/lang/Object";

        code.append(".super ").append(fullSuperClass).append(NL);

        // Generate fields
        for (Field field : ollirResult.getOllirClass().getFields()) {
            code.append(".field ");
            // Corrected: Check AccessModifier for fields based on your Field.java
            if (field.isStaticField()) {
                code.append("static ");
            }
            if (field.getFieldAccessModifier() == AccessModifier.PUBLIC) {
                code.append("public ");
            } else if (field.getFieldAccessModifier() == AccessModifier.PRIVATE) {
                code.append("private ");
            } else if (field.getFieldAccessModifier() == AccessModifier.PROTECTED) {
                code.append("protected ");
            }
            // Final field can also be added if needed: if (field.isFinalField()) { code.append("final "); }
            code.append(field.getFieldName()).append(" ");
            code.append(getDescriptor(field.getFieldType())).append(NL);
        }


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
        String access = "";
        // Corrected: Check AccessModifier for methods based on your Method.java
        if (method.getMethodAccessModifier() == AccessModifier.PUBLIC) access += "public ";
        if (method.getMethodAccessModifier() == AccessModifier.PRIVATE) access += "private ";
        if (method.getMethodAccessModifier() == AccessModifier.PROTECTED) access += "protected ";
        if (method.isStaticMethod()) access += "static ";
        if (method.isFinalMethod()) access += "final "; // Direct method provided by your Method class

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

        // Gerar limites
        int locals = types.getNumLocals(method);
        int stack = types.getMaxStack(method);
        code.append(TAB).append(".limit stack ").append(stack).append(NL);
        code.append(TAB).append(".limit locals ").append(locals).append(NL);

        // Gerar instruções
        for (var inst : method.getInstructions()) {
            // Apply labels to instructions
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

        // Generate code for the right-hand side
        code.append(apply(assign.getRhs()));

        var lhs = assign.getDest();
        if (!(lhs instanceof Operand)) {
            // Handle array assignments: arrayref, index, value -> astore
            if (lhs instanceof ArrayOperand arrayOperand) {
                // arrayref: Your ArrayOperand.java indicates its `name` is the array variable.
                // Applying ArrayOperand directly will load its value (the array reference).
                code.append(apply(arrayOperand));

                // index
                // Your ArrayOperand has getIndexOperands(), which returns ArrayList<Element>
                // Assuming a single index for simplicity, but adjust if multi-dimensional arrays are supported.
                code.append(apply(arrayOperand.getIndexOperands().get(0)));

                // value is already on the stack from rhs
                // Assuming int array (iastore). Adjust based on array's element type.
                Type arrayElementType = ((ArrayType) arrayOperand.getType()).getElementType();
                if (arrayElementType instanceof BuiltinType builtinType) {
                    switch (builtinType.getKind()) {
                        case INT32:
                        case BOOLEAN: // Booleans stored as int/byte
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
            throw new NotImplementedException(lhs.getClass());
        }
        Operand operand = (Operand) lhs;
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
                    // This case should not happen for an assignment to a variable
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
        // Confirmed by your GotoInstruction.java
        return "goto " + gotoInst.getLabel() + NL;
    }

    private String generateGetField(GetFieldInstruction getField) {
        var code = new StringBuilder();

        // Operand 0: the object reference
        var objectRef = getField.getObject(); // This is the object operand
        code.append(apply(objectRef));

        // Operand 1: the field
        var fieldOperand = getField.getField(); // This is the field operand
        String fieldName = ((Operand) fieldOperand).getName();
        String descriptor = getDescriptor(fieldOperand.getType());

        // Get the class name from the object reference type
        String className;
        Type objType = objectRef.getType();
        if (objType instanceof ClassType) {
            className = ((ClassType) objType).getName().replace('.', '/');
        } else {
            throw new RuntimeException("Unsupported object type for getfield: " + objType);
        }

        // Emit getfield instruction
        code.append("getfield ")
                .append(className).append("/")
                .append(fieldName).append(" ")
                .append(descriptor).append(NL);

        return code.toString();
    }


    private String generateSingleOp(SingleOpInstruction singleOp) {
        // Confirmed by your SingleOpInstruction.java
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

        // Determine type prefix for Jasmin instructions (i for int/boolean)
        String typePrefix = "i"; // Default to int/boolean for most operations
        if (!(type instanceof BuiltinType)) {
            throw new NotImplementedException("Unsupported type for binary operation: " + type);
        }

        String op = switch (binaryOp.getOperation().getOpType()) {
            case ADD -> "add";
            case MUL -> "mul";
            case AND -> "and";
            case LTH -> "lt"; // Used for conditional jumps (if_icmplt)
            case GTE -> "ge"; // Used for conditional jumps (if_icmpge)
            case EQ -> "eq";   // Used for conditional jumps (if_icmpeq)
            case NEQ -> "ne";  // Used for conditional jumps (if_icmpne)
            case LTE -> "le";  // Used for conditional jumps (if_icmple)
            case GTH -> "gt";  // Used for conditional jumps (if_icmpgt)
            case SUB -> "sub";
            case DIV -> "div";
            default -> throw new NotImplementedException(binaryOp.getOperation().getOpType());
        };

        // Handle relational operations (LTH, GTE, EQ, NEQ, LTE, GTH)
        // These operations, when part of a BinaryOpInstruction,
        // are expected to leave a boolean (0 or 1) on the stack.
        // They are *not* the conditional jump instructions themselves.
        if (List.of("lt", "ge", "eq", "ne", "le", "gt").contains(op)) {
            String trueLabel = getNewLabel();
            String endLabel = getNewLabel();

            // Perform the comparison and jump if true
            code.append("if_icmp").append(op).append(" ").append(trueLabel).append(NL);
            code.append("iconst_0").append(NL); // If false, push 0
            code.append("goto ").append(endLabel).append(NL);
            code.append(trueLabel).append(":").append(NL);
            code.append("iconst_1").append(NL); // If true, push 1
            code.append(endLabel).append(":").append(NL);
        } else if (op.equals("and")) { // Logical AND
            code.append("iand").append(NL);
        } else { // Arithmetic operations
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
                    case VOID: // Should not happen for return with operand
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
        code.append(apply(putField.getObject()));

        // Operand 1: value to store
        code.append(apply(putField.getValue()));

        // Get field name and descriptor
        var fieldOperand = putField.getField(); // The field operand
        String fieldName = ((Operand) fieldOperand).getName();
        String descriptor = getDescriptor(fieldOperand.getType());

        // Get the class name from the object reference type
        String className;
        Type objType = putField.getObject().getType();
        if (objType instanceof ClassType) {
            className = ((ClassType) objType).getName().replace('.', '/');
        } else {
            throw new RuntimeException("Unsupported object type for putfield: " + objType);
        }

        // Generate the putfield instruction
        code.append("putfield ")
                .append(className).append("/")
                .append(fieldName).append(" ")
                .append(descriptor).append(NL);

        return code.toString();
    }

    private String generateNew(NewInstruction newInst) {
        // In NewInstruction, the "caller" element represents the class name for objects
        // or the array type for arrays.
        Element callerElement = newInst.getCaller();
        StringBuilder code = new StringBuilder();

        // Determine if it's new object or new array based on the type of the caller element
        if (callerElement.getType() instanceof ArrayType arrayType) {
            // This is a new array instruction
            // newarray or anewarray
            // stack: count -> arrayref

            // The size of the array is usually the first element in getArguments()
            // Your NewInstruction.java has `List<Element> arguments`
            if (newInst.getArguments() == null || newInst.getArguments().isEmpty()) {
                throw new RuntimeException("New array instruction must have a size argument.");
            }
            code.append(apply(newInst.getArguments().get(0))); // array size

            Type arrayElementType = arrayType.getElementType();
            if (arrayElementType instanceof BuiltinType builtinType) {
                switch (builtinType.getKind()) {
                    case INT32:
                        code.append("newarray int").append(NL);
                        break;
                    case BOOLEAN: // Assuming boolean arrays are stored as bytes or ints
                        code.append("newarray boolean").append(NL); // Or use 'newarray byte'
                        break;
                    default:
                        throw new NotImplementedException("Unsupported element type for newarray: " + builtinType.getKind());
                }
            } else if (arrayElementType instanceof ClassType) {
                // For object arrays: anewarray
                code.append("anewarray ").append(((ClassType) arrayElementType).getName().replace('.', '/')).append(NL);
            } else {
                throw new NotImplementedException("Unsupported element type for newarray: " + arrayElementType.getClass());
            }

        } else if (callerElement.getType() instanceof ClassType classType) {
            // This is a new object instruction
            String className = classType.getName();
            code.append("new ").append(className.replace('.', '/')).append(NL);
            code.append("dup").append(NL); // Duplicate object reference for constructor call
        } else {
            throw new RuntimeException("Unknown NewInstruction type or invalid caller type: " + callerElement.getType().getClass());
        }
        return code.toString();
    }


    private String generateOpCond(OpCondInstruction opCond) {
        var code = new StringBuilder();
        // OpCondInstruction's condition is an OpInstruction (e.g., BinaryOpInstruction)
        OpInstruction condition = opCond.getCondition(); // Confirmed by your OpCondInstruction.java

        // Push the operands of the condition onto the stack
        // This will usually be two operands for a binary comparison
        for (Element operand : condition.getOperands()) {
            code.append(apply(operand));
        }

        // Get the operator type for the Jasmin instruction
        String jasminOp = "";
        switch (condition.getOperation().getOpType()) { // OpInstruction has getOperation()
            case LTH:
                jasminOp = "lt"; // if_icmplt
                break;
            case LTE:
                jasminOp = "le"; // if_icmple
                break;
            case GTH:
                jasminOp = "gt"; // if_icmpgt
                break;
            case GTE:
                jasminOp = "ge"; // if_icmpge
                break;
            case EQ:
                jasminOp = "eq"; // if_icmpeq
                break;
            case NEQ:
                jasminOp = "ne"; // if_icmpne
                break;
            default:
                throw new NotImplementedException("Unsupported conditional operator for OpCondInstruction: " + condition.getOperation().getOpType());
        }

        // The target label for the jump
        String targetLabel = opCond.getLabel();

        // Generate the Jasmin conditional jump instruction
        code.append("if_icmp").append(jasminOp).append(" ").append(targetLabel).append(NL);
        return code.toString();
    }

    private String generateInvokeVirtual(InvokeVirtualInstruction invokeVirtual) {
        var code = new StringBuilder();

        // Load the object reference (caller element)
        code.append(apply(invokeVirtual.getCaller()));

        // Load arguments onto the stack
        for (Element arg : invokeVirtual.getArguments()) {
            code.append(apply(arg));
        }

        // Get class name from the caller's type
        String className;
        Type callerType = invokeVirtual.getCaller().getType();
        if (callerType instanceof ClassType) {
            className = ((ClassType) callerType).getName().replace('.', '/');
        } else if (callerType instanceof ArrayType) {
            // For array methods like clone(), getClass(), etc., they inherit from Object
            className = "java/lang/Object";
        } else {
            throw new RuntimeException("Unsupported caller type for invokeVirtual: " + callerType.getClass());
        }

        // Get method name (from the OLLIR instruction's methodName field, which is a LiteralElement)
        String methodName = ((LiteralElement) invokeVirtual.getMethodName()).getLiteral();

        // Build method descriptor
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
        // In ArrayLengthInstruction, the array reference is the 'caller' element.
        code.append(apply(arrayLength.getCaller())); // Corrected: Use getCaller()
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

        if (className.equals("io") && methodName.equals("print")) {
            code.append("getstatic java/lang/System/out Ljava/io/PrintStream;").append(NL);
            code.append("swap").append(NL);
            code.append("invokevirtual java/io/PrintStream/println(I)V").append(NL);
            return code.toString();
        }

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

        // Load the object on which the method is invoked (the caller)
        jasmin.append(apply(invokeInstr.getCaller()));

        // Load the arguments (if any)
        for (Element arg : invokeInstr.getArguments()) {
            jasmin.append(apply(arg));
        }

        // Get the class name of the object (caller)
        String className;
        // Your InvokeSpecialInstruction has getSuperClass(), which can be used for <init> calls.
        // For other special invocations, the caller's type is used.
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

        // Extract method name from LiteralElement
        String methodName = ((LiteralElement) invokeInstr.getMethodName()).getLiteral();

        // Build the method descriptor
        StringBuilder desc = new StringBuilder("(");
        for (Element arg : invokeInstr.getArguments()) {
            desc.append(getDescriptor(arg.getType()));
        }
        desc.append(")");
        desc.append(getDescriptor(invokeInstr.getReturnType()));

        // Compose invokespecial instruction
        jasmin.append("invokespecial ")
                .append(className)
                .append("/")
                .append(methodName)
                .append(desc)
                .append("\n");

        return jasmin.toString();
    }
}