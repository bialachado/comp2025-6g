package pt.up.fe.comp2025.analysis.passes;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.analysis.AnalysisVisitor;
import pt.up.fe.comp2025.ast.Kind;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Checks for duplicated declarations in classes and methods.
 * This includes fields, methods, parameters, and local variables.
 */
public class DuplicatedDeclarations extends AnalysisVisitor {

    private String currentMethod;

    @Override
    public void buildVisitor() {
        addVisit(Kind.CLASS_DECL, this::visitClassDecl);
        addVisit(Kind.METHOD_DECL, this::visitMethodDecl);
    }

    private Void visitClassDecl(JmmNode classNode, SymbolTable table) {
        Set<String> seen = new HashSet<>();
        List<String> duplicates = new ArrayList<>();
        for (var field : table.getFields()) {
            if (!seen.add(field.getName())) {
                duplicates.add(field.getName());
            }
        }
        if (!duplicates.isEmpty()) {
            String msg = String.format("Duplicated fields: " + String.join(",", duplicates), classNode);
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    classNode.getLine(),
                    classNode.getColumn(),
                    msg,
                    null
            ));
        }

        seen.clear();
        duplicates.clear();
        for (var method : table.getMethods()) {
            if (!seen.add(method)) {
                duplicates.add(method);
            }
        }
        if (!duplicates.isEmpty()) {
            String msg = String.format("Duplicated methods: " + String.join(",", duplicates), classNode);
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    classNode.getLine(),
                    classNode.getColumn(),
                    msg,
                    null
            ));
        }
        return null;
    }

    private Void visitMethodDecl(JmmNode method, SymbolTable table) {
        currentMethod = method.get("name");
        Set<String> seenParams = new HashSet<>();
        List<String> dupParams = new ArrayList<>();
        for (var param : table.getParameters(currentMethod)) {
            if (!seenParams.add(param.getName())) {
                dupParams.add(param.getName());
            }
        }
        if (!dupParams.isEmpty()) {
            String msg = String.format("Duplicated parameters in method " + currentMethod + ": " + String.join(",", dupParams), method);
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    method.getLine(),
                    method.getColumn(),
                    msg,
                    null
            ));
        }
        Set<String> seenLocals = new HashSet<>();
        List<String> dupLocals = new ArrayList<>();
        for (var local : table.getLocalVariables(currentMethod)) {
            if (!seenLocals.add(local.getName())) {
                dupLocals.add(local.getName());
            }
        }
        if (!dupLocals.isEmpty()) {
            String msg = String.format("Duplicated local variables in method " + currentMethod + ": " + String.join(",", dupLocals), method);
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    method.getLine(),
                    method.getColumn(),
                    msg,
                    null
            ));
        }
        return null;
    }
}
