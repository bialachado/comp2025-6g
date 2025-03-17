package pt.up.fe.comp2025.ast;

import pt.up.fe.comp.jmm.analysis.table.Symbol;
import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp2025.symboltable.JmmSymbolTable;

import java.util.List;

import static pt.up.fe.comp2025.ast.Kind.INTEGER_LITERAL;

/**
 * Classe utilitária para lidar com tipos na AST.
 */
public class TypeUtils {


    private final JmmSymbolTable table;


    public TypeUtils(SymbolTable table) {
        this.table = (JmmSymbolTable) table;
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

    //nota ainda não percebi como fazer a parte para o bool e para a string pq n exitem types para eles
    public Type getExprType(JmmNode expr) {
        Kind kind = Kind.fromString(expr.getKind());

        switch (kind) {
            case INTEGER_LITERAL:
                return newIntType();

            case VAR_REF_EXPR:
                return getVariableType(expr.get("name"));

            case METHOD_DECL:
                return getMethodReturnType(expr.get("name"));

            case METHOD_CALL_EXPR:
                return getMethodReturnType(expr.get("name"));

            case BINARY_EXPR:
                return getBinaryExprType(expr);

            case TYPE:
                return convertType(expr);

            default:
                throw new RuntimeException("Expressão não suportada: " + kind);
        }
    }

    /**
     * Obtém o tipo de uma variável através da tabela de símbolos.
     */
    private Type getVariableType(String varName) {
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

        throw new RuntimeException("Variável não encontrada: " + varName);
    }

    /**
     * Obtém o tipo de retorno de um método.
     */
    private Type getMethodReturnType(String methodName) {
        Type returnType = table.getReturnType(methodName);

        var params = table.getParameters(methodName);

        System.out.println("Method: " + methodName + " Parameters: " + params);

        return returnType;
    }


    /**
     * Determina o tipo resultante de uma operação binária.
     */
    private Type getBinaryExprType(JmmNode expr) {
        String op = expr.get("op");

        switch (op) {
            case "+":
            case "-":
            case "*":
            case "/":
                return newIntType();

            case "<":
            case ">":
            case "<=":
            case ">=":
            case "==":
            case "!=":
            case "&&":
            case "||":
                return newBooleanType();

            default:
                throw new RuntimeException("Operador não suportado: " + op);
        }
    }
}
