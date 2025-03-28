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
        addVisit(Kind.WHILE_STMT, this::verifyStatement);

    }

    private Void visitMethodDecl(JmmNode method, SymbolTable table) {
        currentMethod = method.get("name");
        return null;
    }



    private Void verifyStatement(JmmNode node, SymbolTable table) {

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




}



