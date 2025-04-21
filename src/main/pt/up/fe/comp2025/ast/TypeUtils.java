package pt.up.fe.comp2025.ast;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp2025.symboltable.JmmSymbolTable;

/**
 * Classe utilitária para lidar com tipos na AST.
 */
public class TypeUtils {


    private final JmmSymbolTable table;

    public TypeUtils(SymbolTable table) {
        this.table = (JmmSymbolTable) table;
    }

    private String currentMethod;

    public void setCurrentMethod(String methodName) {
        this.currentMethod = methodName;
    }


    // Métodos para criar tipos básicos
    public static Type newIntType() {
        return new Type("int", false);
    }

    public static Type newBooleanType() {
        return new Type("boolean", false);
    }

    public static Type newStringType() {
        return new Type("String", false);
    }

    public static Type newIntArrayType() {
        return new Type("int", true);
    }

    public static Type newUserType(String name) {
        return new Type(name, false);
    }

    /**
     * Converte um nó TYPE da AST num objeto Type.
     */
    public static Type convertType(JmmNode typeNode) {
        if (!Kind.TYPE.check(typeNode)) {
            throw new IllegalArgumentException("Nó TYPE esperado, mas recebeu: " + typeNode.getKind());
        }

        var name = typeNode.get("name");
        var isArray = name.endsWith("[]");

        if (isArray) {
            name = name.substring(0, name.length() - 2);
        }

        return new Type(name, isArray);
    }

    /**
     * Determina o tipo de uma expressão na AST.
     */
    public Type getExprType(JmmNode expr) {
        String kind = expr.getKind();

        // Casos explícitos para nós de tipo
        switch (kind) {
            case "Int":
                return new Type("int", false);
            case "Boolean":
                return new Type("boolean", false);
            case "IntArray":
            case "ArrayInit":
            case "ArrayDeclaration":
            case "ArrayLiteral":
                return new Type("int", true);
            case "Type":
                String name = expr.get("name");
                boolean isArray = expr.hasAttribute("isArray") && Boolean.parseBoolean(expr.get("isArray"));
                return new Type(name, isArray);
            case "IntegerLiteral":
                return new Type("int", false);
            case "BooleanLiteral":
                return new Type("boolean", false);
            case "VarRefExpr":
            case "Identifier":
                return getVariableType(expr.get("name"));
            case "BinaryExpr":
                return getBinaryExprType(expr);
            case "UnaryExpr":
            case "Negation":
                return new Type("boolean", false);
            case "FuncExpr":
                return getFuncExprType(expr);
            case "StaticMethodCall":
                return getStaticMethodCallType(expr);
            case "NewObject":
                return new Type(expr.get("name"), false);
            case "Object":
                return new Type(table.getClassName(), false);
            case "Parentheses":
            case "Assignment":
                return getExprType(expr.getChild(0));
            default:
                throw new RuntimeException("Unsupported node kind for getExprType: " + kind);
        }
    }

    /**
     * Obtém o tipo de uma variável através da tabela de símbolos.
     */
    public Type getVariableType(String varName) {
        if (currentMethod != null) {
            for (var localVar : table.getLocalVariables(currentMethod)) {
                if (localVar.getName().equals(varName)) {
                    return localVar.getType();
                }
            }
            for (var param : table.getParameters(currentMethod)) {
                if (param.getName().equals(varName)) {
                    return param.getType();
                }
            }
        }
        for (var method : table.getMethods()) {
            for (var localVar : table.getLocalVariables(method)) {
                if (localVar.getName().equals(varName)) {
                    return localVar.getType();
                }
            }
        }
        for (var method : table.getMethods()) {
            for (var param : table.getParameters(method)) {
                if (param.getName().equals(varName)) {
                    return param.getType();
                }
            }
        }
        for (var field : table.getFields()) {
            if (field.getName().equals(varName)) {
                return field.getType();
            }
        }
        return null;
    }

    /**
     * Obtém o tipo de um parâmetro.
     */
    private Type getParameterType(JmmNode param) {
        var type = param.getChildren().get(0);
        return new Type(type.get("name"), Boolean.parseBoolean(type.get("isArray")));
    }

    /**
     * Obtém .
     */
    private static Type getNewExprType(JmmNode newExpr) {
        var className = newExpr.get("name");
        return new Type(className, false);
    }

    /**
     * Obtém o tipo de retorno de um método.
     */
    private Type getMethodReturnType(String methodName) {
        Type returnType = table.getReturnType(methodName);

        var params = table.getParameters(methodName);

        return returnType;
    }


    /**
     * Determina o tipo resultante de uma operação binária.
     */
    private Type getBinaryExprType(JmmNode expr) {
        String op = expr.get("op");

        return switch (op) {
            case "+", "-", "*", "/" -> newIntType();
            case "<", ">", "<=", ">=", "==", "!=", "&&", "||" -> newBooleanType();
            default -> throw new RuntimeException("Operador não suportado: " + op);
        };
    }


    public boolean isAssignable(Type target, Type source) {
        if (source.getName().equals("any")) return true;
        if (target.equals(source)) return true;

        if (!target.isArray() && !source.isArray()) {
            if (source.getName().equals(table.getClassName()) && target.getName().equals(table.getSuper())) {
                return true;
            }

            boolean sourceImported = isImported(source);
            boolean targetImported = isImported(target);

            if (sourceImported && targetImported) {
                return true;
            }
        }

        return false;
    }


    public boolean isImported(Type type) {
        String name = type.getName();
        return table.getImports().stream().anyMatch(imp -> imp.equals(name) || imp.endsWith("." + name)
        );
    }


    private Type getFuncExprType(JmmNode funcExpr) {
        String methodName = funcExpr.get("name");

        if (methodName.equals("length")) {
            return new Type("int", false);
        }

        if (table.getMethods().contains(methodName)) {
            return table.getReturnType(methodName);
        }

        return new Type("any", false);
    }

    private Type getStaticMethodCallType(JmmNode callExpr) {
        String className = callExpr.get("caller");
        String methodName = callExpr.get("name");

        boolean isImported = table.getImports().stream()
                .anyMatch(imp -> imp.endsWith(className));

        if (isImported) {
            return new Type("any", false);
        }

        if (table.getMethods().contains(methodName)) {
            return table.getReturnType(methodName);
        }

        return new Type("unknown", false);
    }

}
