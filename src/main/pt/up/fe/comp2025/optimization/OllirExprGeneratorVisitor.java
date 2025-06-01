package pt.up.fe.comp2025.optimization;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.ast.PreorderJmmVisitor;
import pt.up.fe.comp2025.ast.TypeUtils;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static pt.up.fe.comp2025.ast.Kind.*;

/**
 * Visitor for generating OLLIR expressions from JMM nodes.
 * This visitor traverses the AST and generates OLLIR code for various expressions,
 * including variable references, binary expressions, literals, method calls, etc.
 */
public class OllirExprGeneratorVisitor extends PreorderJmmVisitor<Void, OllirExprResult> {

    private static final String SPACE = " ";
    private static final String ASSIGN = ":=";
    private final String END_STMT = ";\n";

    private final SymbolTable table;

    private final TypeUtils types;
    private final OptimizationUtils ollirTypes;

    private final Map<String, OllirExprResult> fieldTemps = new HashMap<>();

    private String currentMethod;

    public void reset() {
        fieldTemps.clear();
    }

    public void setCurrentMethod(String methodName) {
        this.currentMethod = methodName;
    }

    public OllirExprGeneratorVisitor(SymbolTable table) {
        this.table = table;
        this.types = new TypeUtils(table);
        this.ollirTypes = new OptimizationUtils(types);
    }


    @Override
    protected void buildVisitor() {
        addVisit(VAR_REF_EXPR, this::visitVarRefExpr);
        addVisit(BINARY_EXPR, this::visitBinExpr);
        addVisit(INTEGER_LITERAL, this::visitInteger);
        addVisit(BOOLEAN_LITERAL, this::visitBooleanLiteral);
        addVisit(NEGATION, this::visitNegation);
        addVisit(ARRAY_SUBSCRIPT, this::visitArraySubscript);
        addVisit(ARRAY_LITERAL, this::visitArrayLiteral);
        addVisit(ARRAY_DECLARATION, this::visitArrayDeclaration);
        addVisit(METHOD_CALL_EXPR, this::visitMethodCall);
        addVisit(STATIC_METHOD_CALL, this::visitStaticMethodCall);
        addVisit(NEW_OBJECT, this::visitNewObject);
        addVisit(FUNC_EXPR, this::visitFuncExpr);
        addVisit(OBJECT, this::visitObject);
        addVisit(PARENTHESES, this::visitParens);

        setDefaultVisit(this::defaultVisit);
    }

    private OllirExprResult visitParens(JmmNode node, Void unused) {
        return visit(node.getChild(0));
    }

    private OllirExprResult visitInteger(JmmNode node, Void unused) {
        var intType = TypeUtils.newIntType();
        String ollirIntType = ollirTypes.convertToOllirType(intType);
        String code = node.get("value") + ollirIntType;
        return new OllirExprResult(code);
    }

    private OllirExprResult visitBinExpr(JmmNode node, Void unused) {
        var lhs = visit(node.getChild(0));
        var rhs = visit(node.getChild(1));
        String op = node.get("op");

        if (op.equals("&&") || op.equals("||")) {
            StringBuilder comp = new StringBuilder();
            String resTemp = ollirTypes.generateNextTemp() + ".bool";
            String afterLabel = ollirTypes.generateNextLabel("After");
            String trueLabel = ollirTypes.generateNextLabel("True");
            String falseLabel = ollirTypes.generateNextLabel("False");

            comp.append(lhs.getComputation());

            if (op.equals("&&")) {
                comp.append("if (").append(lhs.getCode()).append(") goto ")
                        .append(trueLabel).append(";\n");
                comp.append("goto ").append(falseLabel).append(";\n");

                comp.append(trueLabel).append(":\n");
                comp.append(rhs.getComputation());
                comp.append("if (").append(rhs.getCode()).append(") goto ")
                        .append(trueLabel + "2").append(";\n"); // segundo true
                comp.append("goto ").append(falseLabel).append(";\n");

                comp.append(trueLabel + "2").append(":\n");
                comp.append(resTemp).append(" :=.bool 1.bool;\n");
                comp.append("goto ").append(afterLabel).append(";\n");

                comp.append(falseLabel).append(":\n");
                comp.append(resTemp).append(" :=.bool 0.bool;\n");
                comp.append("goto ").append(afterLabel).append(";\n");

            } else {
                comp.append("if (").append(lhs.getCode()).append(") goto ")
                        .append(trueLabel).append(";\n");
                comp.append(rhs.getComputation());
                comp.append("if (").append(rhs.getCode()).append(") goto ")
                        .append(trueLabel).append(";\n");

                comp.append(falseLabel).append(":\n");
                comp.append(resTemp).append(" :=.bool 0.bool;\n");
                comp.append("goto ").append(afterLabel).append(";\n");

                comp.append(trueLabel).append(":\n");
                comp.append(resTemp).append(" :=.bool 1.bool;\n");
                comp.append("goto ").append(afterLabel).append(";\n");
            }

            comp.append(afterLabel).append(":\n");

            return new OllirExprResult(resTemp, comp);
        }

        StringBuilder computation = new StringBuilder();
        computation.append(lhs.getComputation());
        computation.append(rhs.getComputation());

        Type resType = types.getExprType(node);
        String resOllirType = ollirTypes.convertToOllirType(resType);
        String code = ollirTypes.generateNextTemp() + resOllirType;

        computation.append(code).append(SPACE)
                .append(ASSIGN).append(resOllirType).append(SPACE)
                .append(lhs.getCode()).append(SPACE);

        computation.append(node.get("op")).append(ollirTypes.convertToOllirType(resType)).append(SPACE)
                .append(rhs.getCode()).append(END_STMT);

        return new OllirExprResult(code, computation);
    }


    public OllirExprResult visitVarRefExpr(JmmNode node, Void unused) {
        String id = node.get("name");
        Type type = types.getExprType(node);
        String ollirType = ollirTypes.convertToOllirType(type);

        boolean isField = table.getFields().stream()
                .anyMatch(f -> f.getName().equals(id))
                && table.getLocalVariables(currentMethod).stream().noneMatch(v -> v.getName().equals(id))
                && table.getParameters(currentMethod).stream().noneMatch(p -> p.getName().equals(id));

        if (isField) {
            if (fieldTemps.containsKey(id)) {
                return fieldTemps.get(id);
            }
            String temp = ollirTypes.generateNextTemp() + ollirType;
            StringBuilder comp = new StringBuilder();
            comp.append(temp)
                    .append(" :=.")
                    .append(ollirType.substring(1))       // tira o ponto do sufixo
                    .append(" getfield(this, ")
                    .append(id).append(ollirType)
                    .append(")")
                    .append(ollirType)
                    .append(END_STMT);

            OllirExprResult res = new OllirExprResult(temp, comp.toString());
            fieldTemps.put(id, res);
            return res;
        }

        return new OllirExprResult(id + ollirType);
    }


    private OllirExprResult visitBooleanLiteral(JmmNode node, Void unused) {
        String value = node.get("value");
        String ollirValue = value.equals("true") ? "1.bool" : "0.bool";
        return new OllirExprResult(ollirValue);
    }


    private OllirExprResult visitNegation(JmmNode node, Void unused) {
        var expr = visit(node.getChild(0));
        String temp = ollirTypes.generateNextTemp() + ".bool";
        StringBuilder comp = new StringBuilder();
        comp.append(expr.getComputation());
        comp.append(temp).append(" :=.bool !.bool ").append(expr.getCode()).append(END_STMT);
        return new OllirExprResult(temp, comp);
    }


    private OllirExprResult visitArraySubscript(JmmNode node, Void unused) {
        var arrayExpr = visit(node.getChild(0));
        var indexExpr = visit(node.getChild(1));

        String temp = ollirTypes.generateNextTemp() + ".i32";
        StringBuilder comp = new StringBuilder();
        comp.append(arrayExpr.getComputation());
        comp.append(indexExpr.getComputation());
        comp.append(temp).append(" :=.i32 ").append(arrayExpr.getCode())
                .append("[").append(indexExpr.getCode()).append("].i32").append(END_STMT);

        return new OllirExprResult(temp, comp);
    }


    private OllirExprResult visitArrayLiteral(JmmNode node, Void unused) {
        int size = node.getChildren().size();
        String arrayTemp = ollirTypes.generateNextTemp() + ".array.i32";
        StringBuilder comp = new StringBuilder();

        // allocate array
        comp.append(arrayTemp).append(" :=.array.i32 new(array, ")
                .append(size).append(".i32).array.i32").append(END_STMT);

        for (int i = 0; i < size; i++) {
            var element = visit(node.getChild(i));
            comp.append(element.getComputation());
            comp.append(arrayTemp).append("[").append(i).append(".i32].i32 :=.i32 ")
                    .append(element.getCode()).append(END_STMT);
        }

        return new OllirExprResult(arrayTemp, comp);
    }


    private OllirExprResult visitMethodCall(JmmNode node, Void unused) {
        var caller = visit(node.getChild(0));
        var args = node.getChildren().stream().skip(1).map(this::visit).toList();
        var returnType = types.getExprType(node);
        String retOllirType = ollirTypes.convertToOllirType(returnType);

        String temp = ollirTypes.generateNextTemp() + retOllirType;
        StringBuilder comp = new StringBuilder();
        comp.append(caller.getComputation());
        args.forEach(a -> comp.append(a.getComputation()));
        comp.append(temp)
                .append(" :=.")
                .append(retOllirType.substring(1))
                .append(" invokevirtual(")
                .append(caller.getCode())
                .append(", \"").append(node.get("name")).append("\"");
        args.forEach(a -> comp.append(", ").append(a.getCode()));
        comp.append(")")
                .append(retOllirType)
                .append(END_STMT);
        return new OllirExprResult(temp, comp);
    }


    private OllirExprResult visitStaticMethodCall(JmmNode node, Void unused) {
        String callerName = node.get("caller");
        String methodName = node.get("name");

        List<OllirExprResult> args = node.getChildren().stream()
                .map(this::visit)
                .collect(Collectors.toList());

        StringBuilder comp = new StringBuilder();
        args.forEach(a -> comp.append(a.getComputation()));

        var returnType = types.getExprType(node);
        String retOllirType = ollirTypes.convertToOllirType(returnType);   // ex.: ".i32"
        String retType = retOllirType.substring(1);           // ex.: "i32"
        String temp = ollirTypes.generateNextTemp() + retOllirType; // e.g. "tmp2.i32"

        boolean isInstance = table.getLocalVariables(currentMethod).stream()
                .anyMatch(v -> v.getName().equals(callerName))
                || table.getParameters(currentMethod).stream()
                .anyMatch(p -> p.getName().equals(callerName))
                || table.getFields().stream()
                .anyMatch(f -> f.getName().equals(callerName))
                || callerName.equals("this");

        String callTarget;
        if (isInstance) {
            var local = table.getLocalVariables(currentMethod).stream()
                    .filter(v -> v.getName().equals(callerName))
                    .findFirst();
            if (local.isPresent()) {
                callTarget = callerName + "." + local.get().getType().getName();
            } else {
                var param = table.getParameters(currentMethod).stream()
                        .filter(p -> p.getName().equals(callerName))
                        .findFirst();
                if (param.isPresent()) {
                    callTarget = callerName + "." + param.get().getType().getName();
                } else {
                    if (callerName.equals("this")) {
                        callTarget = "this." + table.getClassName();
                    } else {
                        var field = table.getFields().stream()
                                .filter(f -> f.getName().equals(callerName))
                                .findFirst()
                                .orElseThrow(() -> new RuntimeException("Unknown caller: " + callerName));
                        callTarget = callerName + "." + field.getType().getName();
                    }
                }
            }
        } else {
            callTarget = callerName;
        }

        comp.append(temp)
                .append(" :=.")
                .append(retType)
                .append(isInstance ? " invokevirtual(" : " invokestatic(")
                .append(callTarget)
                .append(", \"").append(methodName).append("\"");
        args.forEach(a -> comp.append(", ").append(a.getCode()));
        comp.append(")")
                .append(retOllirType)
                .append(END_STMT);

        return new OllirExprResult(temp, comp);
    }


    private OllirExprResult visitNewObject(JmmNode node, Void unused) {
        String className = node.get("name");
        String temp = ollirTypes.generateNextTemp() + "." + className;
        StringBuilder comp = new StringBuilder();
        comp.append(temp)
                .append(" :=.")
                .append(className)
                .append(" new(")
                .append(className)
                .append(").")
                .append(className)
                .append(END_STMT);
        comp.append("invokespecial(")
                .append(temp).append(", \"<init>\").V")
                .append(END_STMT);
        return new OllirExprResult(temp, comp);
    }


    private OllirExprResult visitFuncExpr(JmmNode node, Void unused) {
        if (node.get("name").equals("length")) {
            var arr = visit(node.getChild(0));
            String temp = ollirTypes.generateNextTemp() + ".i32";
            StringBuilder comp = new StringBuilder();
            comp.append(arr.getComputation());
            comp.append(temp).append(" :=.i32 arraylength(")
                    .append(arr.getCode()).append(").i32").append(END_STMT);
            return new OllirExprResult(temp, comp);
        }
        if (node.getNumChildren() == 0) {
            return OllirExprResult.EMPTY;
        }

        var callerNode = node.getChild(0);
        var caller = visit(callerNode);

        var args = node.getChildren().stream()
                .skip(1)
                .map(this::visit)
                .collect(Collectors.toList());

        var returnType = types.getExprType(node);
        String retOllirType = ollirTypes.convertToOllirType(returnType);
        String temp = ollirTypes.generateNextTemp() + retOllirType;

        StringBuilder comp = new StringBuilder();
        comp.append(caller.getComputation());
        args.forEach(a -> comp.append(a.getComputation()));

        comp.append(temp)
                .append(" :=.")
                .append(retOllirType.substring(1))
                .append(" invokevirtual(")
                .append(caller.getCode())
                .append(", \"").append(node.get("name")).append("\"");

        args.forEach(a -> comp.append(", ").append(a.getCode()));
        comp.append(")")
                .append(retOllirType)
                .append(END_STMT);

        return new OllirExprResult(temp, comp);
    }


    private OllirExprResult visitObject(JmmNode node, Void unused) {
        return visitVarRefExpr(node, unused);
    }


    private OllirExprResult visitArrayDeclaration(JmmNode node, Void unused) {
        OllirExprResult sizeRes = visit(node.getChild(0));
        StringBuilder comp = new StringBuilder(sizeRes.getComputation());

        String sizeCode = sizeRes.getCode();
        String code = "new(array, " + sizeCode + ").array.i32";

        return new OllirExprResult(code, comp);
    }


    private OllirExprResult defaultVisit(JmmNode node, Void unused) {

        for (var child : node.getChildren()) {
            visit(child);
        }

        return OllirExprResult.EMPTY;
    }

}
