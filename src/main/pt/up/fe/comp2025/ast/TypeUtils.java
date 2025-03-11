package pt.up.fe.comp2025.ast;

import pt.up.fe.comp.jmm.analysis.table.Symbol;
import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp2025.symboltable.JmmSymbolTable;

import java.util.List;

import static pt.up.fe.comp2025.ast.Kind.INTEGER_LITERAL;

/**
 * Utility methods regarding types.
 */
public class TypeUtils {


    private final  JmmSymbolTable table;

    public TypeUtils(SymbolTable table) {
        this.table = (JmmSymbolTable) table;
    }

    public static Type newIntType() {
        return new Type("int", false);
    }

    public static Type newBooleanType() {
        return new Type("boolean", false);
    }

    public static Type newStringType() {
        return new Type("String", false);
    }


    //converte o tipo do node da Abstract Syntax Table para um tipo de obj
    public static Type convertType(JmmNode typeNode) {

        var name = typeNode.get("name");

        var isArray = name.endsWith("[]");//se acaba com [] então é um array lol

        if(isArray){
            name=name.substring(0,name.length()-2);
        }

        return new Type(name, isArray);
    }


    /**
     * Gets the {@link Type} of an arbitrary expression.
     *
     * @param expr
     * @return
     */

    //nota ainda não percebi como fazer a parte para o bool e para a string pq n exitem types para eles
    public Type getExprType(JmmNode expr) {

        Kind kind = Kind.fromString(expr.getKind());

        switch ( kind){
            case INTEGER_LITERAL:
                return newIntType();
            case  VAR_REF_EXPR:
                String varName = expr.get("name");
                for (var method : table.getMethods()) {
                    List<Symbol> locals = table.getLocalVariables(method);
                    List<Symbol> params = table.getParameters(method);

                    for (Symbol local : locals) {
                        if (local.getName().equals(varName)) {
                            return local.getType();
                        }
                    }

                    for (Symbol param : params) {
                        if (param.getName().equals(varName)) {
                            return param.getType();
                        }
                    }
                }
                for (Symbol field : table.getFields()) {
                    if (field.getName().equals(varName)) {
                        return field.getType();
                    }
                }

                throw new RuntimeException("Variable not found: " + varName);
            case METHOD_DECL:
                String methodName = expr.get("name");
                return table.getReturnType(methodName);
            case BINARY_EXPR:
                String op= expr.get("op");
                switch (op){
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
                        return newBooleanType();

                    case "&&":
                    case "||":
                        return newBooleanType();

                    default:
                        throw new RuntimeException("Op não é suportado: " + op);
                }

            default:
                throw new RuntimeException("Expreção não é suportada: " + kind);
        }
    }
    /**
     * Enum that mirrors the nodes that are supported by the AST.
     *
     * public enum Kind {
     *     PROGRAM,
     *     CLASS_DECL,
     *     VAR_DECL,
     *     TYPE,
     *     METHOD_DECL,
     *     PARAM,
     *     STMT,
     *     ASSIGN_STMT,
     *     RETURN_STMT,
     *     EXPR,
     *     BINARY_EXPR,
     *     INTEGER_LITERAL,
     *     VAR_REF_EXPR;
     */

}
