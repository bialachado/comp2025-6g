package pt.up.fe.comp2025.analysis.passes;


import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.analysis.AnalysisVisitor;
import pt.up.fe.comp2025.ast.Kind;
import pt.up.fe.comp2025.ast.TypeUtils;

import java.util.List;
import java.util.Objects;

/*
 * Array cannot be used in arithmetic operations (e.g. array1 + array2 is an error)
 * Array access is done over an array
 * Array access index is an expression of type integer
 */
public class Conditions extends AnalysisVisitor {


    private String currentMethod;

    @Override
    public void buildVisitor() {

        //addVisit(Kind.METHOD_DECL, this::visitMethodDecl);
        addVisit(Kind.WHILE_STMT, this::verifyWhileStatement);
        addVisit(Kind.IF_STMT, this::verifyIfStatement);
        addVisit(Kind.EXPR_STMT, this::verifyStatement);
    }

    private Void visitMethodDecl(JmmNode method, SymbolTable table) {
        currentMethod = method.get("name");
        return null;
    }



    private Void verifyWhileStatement(JmmNode node, SymbolTable table) {

        System.out.println("Statement---------\n");
        JmmNode left = node.getChild(0);
        JmmNode right = node.getChild(1);

        TypeUtils typeUtils = new TypeUtils(table);

        Type leftType = typeUtils.getExprType(left);

        if(!leftType.getName().equals("boolean")){
            var message = String.format(
                    "'%s' is not a boolean.", leftType.getName()
            );
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    node.getLine(),
                    node.getColumn(),
                    message,
                    null)
            );
        }
        return null;

    }

    private Void verifyIfStatement(JmmNode ifNode, SymbolTable table) {

        System.out.println("If Statement---------\n");

        TypeUtils typeUtils = new TypeUtils(table);

        JmmNode condition = ifNode.getChild(0);

       checkBooleanCondition(condition, ifNode, typeUtils);

        for(int i=1; i<ifNode.getChildren().size(); i++){
            JmmNode child = ifNode.getChild(i);
            if(child.getKind().equals("ELSE")){
                JmmNode elseNode = child.getChild(0);
                for(int j=0; j<elseNode.getChildren().size(); j++){
                    JmmNode elseChild = elseNode.getChild(j);
                    if(elseChild.getKind().equals(Kind.IF_STMT)){
                        verifyIfStatement(elseChild, table);
                    }
                }
            }
        }
        return null;

    }

    private void checkBooleanCondition(JmmNode condition, JmmNode node, TypeUtils typeUtils) {
        Type conditionType = typeUtils.getExprType(condition);
        if (!conditionType.getName().equals("boolean")) {
            var message = String.format(
                    "'%s' is not a boolean.", conditionType.getName()
            );
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    node.getLine(),
                    node.getColumn(),
                    message,
                    null)
            );
        }
    }

    private Void verifyStatement(JmmNode statement, SymbolTable table) {

            System.out.println("Verifying Boolean Statement---------\n");

            TypeUtils typeUtils = new TypeUtils(table);

            // Obtém o nó da expressão no statement
            JmmNode expr = statement.getChild(0);

            // Obtém o tipo da expressão
            Type exprType = typeUtils.getExprType(expr);

            // Se não for booleano, gera um erro semântico
            if (!exprType.getName().equals("boolean")) {
                var message = String.format(
                        "Expression '%s' should be of type boolean, but it is of type '%s'.",
                        expr.getKind(), exprType.getName()
                );
                addReport(Report.newError(
                        Stage.SEMANTIC,
                        statement.getLine(),
                        statement.getColumn(),
                        message,
                        null)
                );
            }

            return null;
        }

}



