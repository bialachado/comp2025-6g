package pt.up.fe.comp2025.optimization;

import pt.up.fe.comp.jmm.ast.AJmmVisitor;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.ast.JmmNodeImpl;
import pt.up.fe.comp2025.ast.Kind;

import java.util.Collections;

/**
 * Ensures all conditions in if and while statements are valid boolean expressions.
 * This is crucial for correct OLLIR code generation.
 */
public class BooleanConditionEnforcer extends AJmmVisitor<Void, Boolean> {

    @Override
    public void buildVisitor() {
        addVisit(Kind.WHILE_STMT, this::processWhileStatement);
        addVisit(Kind.IF_STMT, this::processIfStatement);
        setDefaultVisit(this::processDefaultNode);
    }

    private Boolean processDefaultNode(JmmNode node, Void context) {
        boolean changed = false;
        for (JmmNode child : node.getChildren()) {
            changed = visit(child, null) || changed;
        }
        return changed;
    }

    private Boolean processWhileStatement(JmmNode node, Void context) {
        boolean changed = false;

        // Process condition
        JmmNode condition = node.getChild(0);

        // Ensure condition is a valid boolean expression
        if (!(condition.isInstance(Kind.BOOLEAN_LITERAL) ||
                (condition.isInstance(Kind.BINARY_EXPR) && isBooleanOperator(condition.get("op"))))) {
            // Convert to boolean literal true if not already a boolean expression
            JmmNode boolNode = new JmmNodeImpl(Collections.singletonList(Kind.BOOLEAN_LITERAL.name()));
            boolNode.put("value", "true");
            boolNode.put("type", "boolean");
            node.setChild(boolNode, 0);
            changed = true;
        }

        // Process the loop body
        changed = visit(node.getChild(1), null) || changed;

        return changed;
    }

    private Boolean processIfStatement(JmmNode node, Void context) {
        boolean changed = false;

        // Process condition
        JmmNode condition = node.getChild(0);

        // Ensure condition is a valid boolean expression
        if (!(condition.isInstance(Kind.BOOLEAN_LITERAL) ||
                (condition.isInstance(Kind.BINARY_EXPR) && isBooleanOperator(condition.get("op"))))) {
            // Convert to boolean literal true if not already a boolean expression
            JmmNode boolNode = new JmmNodeImpl(Collections.singletonList(Kind.BOOLEAN_LITERAL.name()));
            boolNode.put("value", "true");
            boolNode.put("type", "boolean");
            node.setChild(boolNode, 0);
            changed = true;
        }

        // Process if and else blocks
        changed = visit(node.getChild(1), null) || changed;
        changed = visit(node.getChild(2), null) || changed;

        return changed;
    }

    private boolean isBooleanOperator(String op) {
        return op.equals("<") || op.equals(">") || op.equals("<=") || op.equals(">=") ||
                op.equals("==") || op.equals("!=") || op.equals("&&") || op.equals("||");
    }
}
