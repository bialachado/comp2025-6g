package pt.up.fe.comp2025.analysis.passes;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.analysis.AnalysisVisitor;
import pt.up.fe.comp2025.ast.Kind;
import pt.up.fe.comp2025.ast.TypeUtils;

/**
 * Verifies the usage of 'this' in the code.
 * Ensures that 'this' is not used in static methods and that assignments to 'this'
 * are valid according to the class hierarchy.
 */
public class ThisVerifier extends AnalysisVisitor {

    private String currentClass;
    private String superClass;
    private TypeUtils typeUtils;
    private boolean isStaticMethod;

    @Override
    public void buildVisitor() {
        addVisit(Kind.CLASS_DECL, this::visitClassDecl);
        addVisit(Kind.ASSIGNMENT, this::visitAssignment);
        addVisit(Kind.METHOD_HAS_RETURN, this::visitMethodDecl);
        addVisit(Kind.METHOD_DOES_NOT_HAVE_RETURN, this::visitMethodDecl);
        addVisit(Kind.OBJECT, this::visitThis);
    }

    private Void visitClassDecl(JmmNode classNode, SymbolTable table) {
        currentClass = classNode.get("name");
        superClass = classNode.hasAttribute("extendsName") ? classNode.get("extendsName") : null;
        typeUtils = new TypeUtils(table);
        return null;
    }

    private Void visitAssignment(JmmNode assignment, SymbolTable table) {
        JmmNode left = assignment.getChild(0);
        JmmNode right = assignment.getChild(1);

        if (!Kind.OBJECT.check(right)) return null;

        Type leftType = typeUtils.getExprType(left);
        Type thisType = new Type(currentClass, false);

        if (leftType.equals(thisType)) return null;

        if (superClass != null && leftType.getName().equals(superClass)) return null;

        String msg = String.format("'%s' does not have the same type as '%s'.", leftType.getName(), thisType.getName());
        addReport(Report.newError(
                Stage.SEMANTIC,
                assignment.getLine(),
                assignment.getColumn(),
                msg,
                null
        ));

        return null;
    }

    private Void visitMethodDecl(JmmNode methodDecl, SymbolTable table) {
        isStaticMethod = Boolean.parseBoolean(methodDecl.get("isMain"));
        return null;
    }

    private Void visitThis(JmmNode thisNode, SymbolTable table) {
        if (isStaticMethod) {
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    thisNode.getLine(),
                    thisNode.getColumn(),
                    "Cannot use 'this' in a static context.",
                    null
            ));
        }
        return null;
    }
}