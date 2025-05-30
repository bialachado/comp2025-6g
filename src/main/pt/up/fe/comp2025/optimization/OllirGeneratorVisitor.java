package pt.up.fe.comp2025.optimization;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.AJmmVisitor;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp2025.ast.TypeUtils;

import java.util.stream.Collectors;

import static pt.up.fe.comp2025.ast.Kind.*;

/**
 * Generates OLLIR code from JmmNodes that are not expressions.
 */
public class OllirGeneratorVisitor extends AJmmVisitor<Void, String> {

    private static final String SPACE = " ";
    private static final String ASSIGN = ":=";
    private final String END_STMT = ";\n";
    private final String NL = "\n";
    private final String L_BRACKET = " {\n";
    private final String R_BRACKET = "}\n";


    private final SymbolTable table;

    private final TypeUtils types;
    private final OptUtils ollirTypes;


    private final OllirExprGeneratorVisitor exprVisitor;

    private String currentMethod;

    public OllirGeneratorVisitor(SymbolTable table) {
        this.table = table;
        this.types = new TypeUtils(table);
        this.ollirTypes = new OptUtils(types);
        exprVisitor = new OllirExprGeneratorVisitor(table);
    }


    @Override
    protected void buildVisitor() {

        addVisit(PROGRAM, this::visitProgram);
        addVisit(CLASS_DECL, this::visitClass);
        addVisit(METHOD_DECL, this::visitMethodDecl);
        addVisit(PARAM, this::visitParam);
        addVisit(RETURN_STMT, this::visitReturn);
        addVisit(ASSIGNMENT, this::visitAssignStmt);
        addVisit(ARRAY_ASSIGN, this::visitArrayAssignStmt);
        addVisit(EXPR_STMT, this::visitExprStmt);
        addVisit(IF_STMT, this::visitIfStmt);
        addVisit(WHILE_STMT, this::visitWhileStmt);

        setDefaultVisit(this::defaultVisit);
    }


    // Visitar recursivamente os filhos de um nó (root)
    private String visitProgram(JmmNode node, Void unused) {

        StringBuilder code = new StringBuilder();

        for (String imp : table.getImports()) {
            code.append("import ")
                    .append(imp)
                    .append(";")
                    .append(NL);
        }
        code.append(NL);

        node.getChildren().stream()
                .map(this::visit)
                .forEach(code::append);

        return code.toString();
    }


    // Visitar nó CLASS_DECL
    private String visitClass(JmmNode node, Void unused) {

        StringBuilder code = new StringBuilder();

        // Nome da class (e super classe)
        code.append(NL);
        code.append(table.getClassName());
        var superName = table.getSuper();
        if (superName != null && !superName.isEmpty()) {
            code.append(" extends ").append(superName);
        }

        code.append(L_BRACKET);
        code.append(NL);
        code.append(NL);

        // Fields da class
        for (var field : table.getFields()) {
            code.append("    .field ")
                    .append(field.getName())
                    .append(ollirTypes.toOllirType(field.getType()))
                    .append(";").append(NL);
        }
        code.append(NL);

        // Construtor da class
        code.append(buildConstructor());
        code.append(NL);

        // Métodos da class
        for (var child : node.getChildren(METHOD_DECL)) {
            var result = visit(child, null);
            code.append(result);
        }

        code.append(R_BRACKET);

        return code.toString();
    }


    // Auxiliar - Construtor da class
    private String buildConstructor() {

        return """
                .construct %s().V {
                    invokespecial(this, "<init>").V;
                }
                """.formatted(table.getClassName());
    }


    // Visitar nó METHOD_DECL
    private String visitMethodDecl(JmmNode node, Void unused) {

        this.currentMethod = node.get("name");
        exprVisitor.setCurrentMethod(this.currentMethod);
        exprVisitor.reset();

        StringBuilder code = new StringBuilder(".method ");

        boolean isPublic = node.getBoolean("isPublic", false);

        if (isPublic) {
            code.append("public ");
        }

        boolean isMain = node.getBoolean("isMain", false);

        if (isMain) {
            code.append("static ");
        }

        // name
        var name = node.get("name");
        code.append(name);

        // params
        String paramList = "";
        if (isMain) {
            paramList = "args.array.String";
        } else {
            var paramsNodes = node.getChildren(PARAMS);
            if (paramsNodes.isEmpty()) {
                paramList = "";
            } else {
                paramList = paramsNodes.get(0).getChildren(PARAM)
                        .stream()
                        .map(this::visit)
                        .collect(Collectors.joining(", "));
            }
        }
        code.append("(").append(paramList).append(")");

        // type
        Type retType;
        if (isMain) {
            retType = new Type("void", false);
        } else {
            retType = types.getExprType(node.getChild(0));
        }
        code.append(ollirTypes.toOllirType(retType));
        code.append(L_BRACKET).append(NL);


        // rest of its children stmts
        var stmtsCode = node.getChildren(STMT).stream()
                .map(this::visit)
                .collect(Collectors.joining("\n   ", "   ", ""));

        code.append(stmtsCode);

        // return
        if (isMain) {
            code.append("    ret.V;").append(NL);
        } else {
            for (var ret : node.getChildren(RETURN_STMT)) {
                code.append("    ").append(visit(ret, null)).append(NL);
            }
        }

        code.append(R_BRACKET);
        code.append(NL);

        return code.toString();
    }


    // Visitar nós de parametros
    private String visitParam(JmmNode node, Void unused) {

        var typeCode = ollirTypes.toOllirType(node.getChild(0));
        var id = node.get("paramName");

        String code = id + typeCode;

        return code;
    }


    // Visitar o nó com o return
    private String visitReturn(JmmNode node, Void unused) {
        var declaredRet = table.getReturnType(currentMethod);
        Type retType = node.getNumChildren() > 0
                ? new Type(declaredRet.getName(), declaredRet.isArray())
                : new Type("void", false);

        var expr = node.getNumChildren() > 0
                ? exprVisitor.visit(node.getChild(0))
                : OllirExprResult.EMPTY;

        StringBuilder code = new StringBuilder();
        code.append(expr.getComputation());

        String ollirRetType = ollirTypes.toOllirType(retType);
        code.append("ret").append(ollirRetType).append(" ");

        String exprCode = expr.getCode();
        String baseName = exprCode.contains(".")
                ? exprCode.substring(0, exprCode.indexOf('.'))
                : exprCode;
        code.append(baseName).append(ollirRetType).append(END_STMT);

        return code.toString();
    }


    private String visitAssignStmt(JmmNode node, Void unused) {
        var rhs = exprVisitor.visit(node.getChild(1));
        StringBuilder code = new StringBuilder();
        code.append(rhs.getComputation());

        var left = node.getChild(0);
        Type thisType = types.getExprType(left);
        String typeString = ollirTypes.toOllirType(thisType);
        String varName = left.get("name");

        boolean isField =
                table.getFields().stream().anyMatch(f -> f.getName().equals(varName))
                        && table.getLocalVariables(currentMethod).stream().noneMatch(v -> v.getName().equals(varName))
                        && table.getParameters(currentMethod).stream().noneMatch(p -> p.getName().equals(varName));

        if (isField) {
            code.append("putfield(this, ")
                    .append(varName).append(typeString)
                    .append(", ").append(rhs.getCode())
                    .append(").V").append(END_STMT);
        } else {
            code.append(varName).append(typeString).append(" ")
                    .append(ASSIGN).append(typeString).append(" ")
                    .append(rhs.getCode()).append(END_STMT);
        }

        return code.toString();
    }


    private String visitArrayAssignStmt(JmmNode node, Void unused) {
        var idx = exprVisitor.visit(node.getChild(1));
        var val = exprVisitor.visit(node.getChild(2));
        StringBuilder code = new StringBuilder();
        code.append(idx.getComputation());
        code.append(val.getComputation());

        String varName = node.getChild(0).get("name");
        Type arrayT = types.getExprType(node.getChild(0));
        String arrayO = ollirTypes.toOllirType(arrayT);        // ex: ".array.i32"
        String elemO = ollirTypes.toOllirType(new Type(arrayT.getName(), false)); // ex: ".i32"

        code.append(varName)
                .append("[")
                .append(idx.getCode())
                .append("].")
                .append(elemO.substring(1))         // retira o ponto
                .append(" :=.")
                .append(elemO.substring(1))
                .append(" ")
                .append(val.getCode())
                .append(";\n");

        return code.toString();
    }


    private String visitExprStmt(JmmNode node, Void unused) {
        var child = node.getChild(0);
        StringBuilder code = new StringBuilder();

        if (child.isInstance(STATIC_METHOD_CALL)) {
            var call = child;
            var args = call.getChildren().stream()
                    .map(exprVisitor::visit)
                    .toList();
            args.forEach(a -> code.append(a.getComputation()));

            String callerName = call.get("caller");
            boolean isStaticCall =
                    callerName.equals(table.getClassName())
                            || callerName.equals(table.getSuper())
                            || table.getImports().contains(callerName);

            String callTarget;
            if (!isStaticCall) {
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
                    } else if (callerName.equals("this")) {
                        callTarget = "this." + table.getClassName();
                    } else {
                        var field = table.getFields().stream()
                                .filter(f -> f.getName().equals(callerName))
                                .findFirst()
                                .orElseThrow();
                        callTarget = callerName + "." + field.getType().getName();
                    }
                }
            } else {
                callTarget = callerName;
            }

            code.append(isStaticCall ? "invokestatic(" : "invokevirtual(")
                    .append(callTarget)
                    .append(", \"").append(call.get("name")).append("\"");
            args.forEach(a -> code.append(", ").append(a.getCode()));
            code.append(")")
                    .append(".V")
                    .append(";")
                    .append("\n");

        } else if (child.isInstance(METHOD_CALL_EXPR)) {
            var call = child;
            var obj = exprVisitor.visit(call.getChild(0));
            var args = call.getChildren().stream().skip(1)
                    .map(exprVisitor::visit)
                    .toList();

            code.append(obj.getComputation());
            args.forEach(a -> code.append(a.getComputation()));

            var retType = types.getExprType(call);
            String ollirRet = ollirTypes.toOllirType(retType);
            code.append(ollirTypes.nextTemp())
                    .append(ollirRet)
                    .append(" :=.")
                    .append(retType.getName())
                    .append(" invokevirtual(")
                    .append(obj.getCode())
                    .append(", \"").append(call.get("name")).append("\"");
            args.forEach(a -> code.append(", ").append(a.getCode()));
            code.append(")")
                    .append(ollirRet)
                    .append(";")
                    .append("\n");

        } else {
            var res = exprVisitor.visit(child);
            code.append(res.getComputation());
        }

        return code.toString();
    }


    private String visitIfStmt(JmmNode node, Void unused) {
        var cond = exprVisitor.visit(node.getChild(0));
        String thenL = ollirTypes.nextTemp("Then");
        String elseL = ollirTypes.nextTemp("Else");
        String endL = ollirTypes.nextTemp("EndIf");

        StringBuilder code = new StringBuilder();
        code.append(cond.getComputation());
        String conditionCode = cond.getCode().trim();
        if (conditionCode.isEmpty()) {
            conditionCode = "1.bool"; // fallback to true to avoid invalid OLLIR
        } else if (!conditionCode.contains(".")) {
            // assume it's an integer or boolean literal without type info
            if (conditionCode.equals("true")) conditionCode = "1.bool";
            else if (conditionCode.equals("false")) conditionCode = "0.bool";
            else conditionCode = conditionCode + ".i32 < 1.i32"; // fallback comparison
        }

        code.append("if (").append(conditionCode).append(") goto ").append(thenL).append(END_STMT);
        code.append("goto ").append(elseL).append(END_STMT);
        code.append(thenL).append(":\n");
        code.append(visit(node.getChild(1), null));
        code.append(NL);
        code.append("goto ").append(endL).append(END_STMT);
        code.append(elseL).append(":\n");
        code.append(visit(node.getChild(2), null));
        code.append(NL);
        code.append(endL).append(":\n");
        return code.toString();
    }

    private String visitWhileStmt(JmmNode node, Void unused) {
        String loopL = ollirTypes.nextTemp("Loop");
        String bodyL = ollirTypes.nextTemp("Body");
        String endL = ollirTypes.nextTemp("EndLoop");

        var cond = exprVisitor.visit(node.getChild(0));

        StringBuilder code = new StringBuilder();
        code.append(loopL).append(":\n");
        code.append(cond.getComputation());
        String conditionCode = cond.getCode().trim();
        if (conditionCode.isEmpty()) {
            conditionCode = "1.bool";
        } else if (!conditionCode.contains(".")) {
            if (conditionCode.equals("true")) conditionCode = "1.bool";
            else if (conditionCode.equals("false")) conditionCode = "0.bool";
            else conditionCode = conditionCode + ".i32 < 1.i32";
        }

        code.append("if (").append(conditionCode).append(") goto ").append(bodyL).append(END_STMT);
        code.append("goto ").append(endL).append(END_STMT);
        code.append(bodyL).append(":\n");
        code.append(visit(node.getChild(1), null));
        code.append(NL);
        code.append("goto ").append(loopL).append(END_STMT);
        code.append(endL).append(":\n");
        return code.toString();
    }


    /**
     * Default visitor. Visits every child node and return an empty string.
     *
     * @param node
     * @param unused
     * @return
     */
    private String defaultVisit(JmmNode node, Void unused) {
        StringBuilder code = new StringBuilder();
        for (var child : node.getChildren()) {
            code.append(visit(child, null));
        }

        return code.toString();
    }
}
