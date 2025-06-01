package pt.up.fe.comp2025.optimization;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.ast.AJmmVisitor;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.ast.JmmNodeImpl;
import pt.up.fe.comp2025.ast.Kind;

import java.util.HashMap;
import java.util.List;

/**
 * Optimizer for constant folding in the AST.
 * This optimization evaluates constant expressions at compile time,
 * replacing them with their computed values in the AST.
 */
public class OptimizerConstantFolding extends AJmmVisitor<HashMap<String, JmmNode>, String> {

    private SymbolTable symbolTable;
    private boolean hasChanged;
    private boolean destructive;

    public OptimizerConstantFolding(SymbolTable table, boolean destructive) {
        this.symbolTable = table;
        this.hasChanged = false;
        this.destructive = destructive;
    }

    @Override
    protected void buildVisitor() {
        addVisit(Kind.NEGATION, this::handleNegationExpression);
        addVisit(Kind.PARENTHESES, this::handleParenthesesExpression);
        addVisit(Kind.BINARY_EXPR, this::handleBinaryExpression);
        addVisit(Kind.ASSIGNMENT, this::handleAssignmentStatement);
        addVisit(Kind.WHILE_STMT, this::handleWhileStatement);
        setDefaultVisit(this::processDefaultNode);
    }

    private String processDefaultNode(JmmNode node, HashMap<String, JmmNode> contextMap) {
        for (JmmNode child : node.getChildren()) {
            visit(child, contextMap);
        }
        return "";
    }

    private String handleNegationExpression(JmmNode node, HashMap<String, JmmNode> contextMap) {
        JmmNode operand = node.getChild(0);

        if (operand.isInstance(Kind.BOOLEAN_LITERAL)) {
            if (!destructive) return "";

            JmmNode parent = node.getParent();
            Integer index = node.getIndexOfSelf();
            JmmNode newNode = new JmmNodeImpl(List.of(Kind.BOOLEAN_LITERAL.toString()));

            newNode.put("value", operand.get("value").equals("true") ? "false" : "true");

            parent.setChild(newNode, index);
            hasChanged = true;
            return "modified";
        }

        visit(operand, contextMap);
        return "";
    }

    private String handleAssignmentStatement(JmmNode node, HashMap<String, JmmNode> contextMap) {
        visit(node.getChild(1), contextMap);
        return "";
    }

    private String handleParenthesesExpression(JmmNode node, HashMap<String, JmmNode> contextMap) {
        visit(node.getChild(0), contextMap);
        return "";
    }

    private String handleBinaryExpression(JmmNode node, HashMap<String, JmmNode> contextMap) {
        String operator = node.get("op");

        if (node.getChildren().size() != 2) {
            System.out.println("ERROR: Not a valid binary expression.");
            return "";
        }

        JmmNode leftOperand = node.getChild(0);
        JmmNode rightOperand = node.getChild(1);

        visit(leftOperand, contextMap);
        visit(rightOperand, contextMap);

        if ("&&".equals(operator)
                && leftOperand.isInstance(Kind.BOOLEAN_LITERAL)
                && rightOperand.isInstance(Kind.BOOLEAN_LITERAL)) {

            if (!destructive) return "";

            String result = ("true".equals(leftOperand.get("value")) && "true".equals(rightOperand.get("value"))) ? "true" : "false";

            JmmNode newNode = new JmmNodeImpl(List.of(Kind.BOOLEAN_LITERAL.toString()));
            newNode.put("value", result);
            updateNode(node, newNode);
            hasChanged = true;
            return "modified";
        }

        if (leftOperand.isInstance(Kind.INTEGER_LITERAL) && rightOperand.isInstance(Kind.INTEGER_LITERAL)) {
            if (!destructive) return "";

            int leftInt = Integer.parseInt(leftOperand.get("value"));
            int rightInt = Integer.parseInt(rightOperand.get("value"));

            int computed = switch (operator) {
                case "+" -> leftInt + rightInt;
                case "-" -> leftInt - rightInt;
                case "*" -> leftInt * rightInt;
                case "/" -> {
                    if (rightInt == 0) {
                        System.out.println("Warning: Division by zero detected");
                        yield leftInt; // ou simplesmente retorna ""
                    }
                    yield leftInt / rightInt;
                }
                default -> {
                    System.out.println("Unsupported operator: " + operator);
                    yield 0;
                }
            };

            JmmNode newNode = new JmmNodeImpl(List.of(Kind.INTEGER_LITERAL.toString()));
            newNode.put("value", Integer.toString(computed));
            updateNode(node, newNode);
            hasChanged = true;
            return "modified";
        }

        return "";
    }

    private String handleWhileStatement(JmmNode node, HashMap<String, JmmNode> contextMap) {
        visit(node.getChild(1), contextMap);
        visit(node.getChild(0), contextMap);
        return "";
    }

    private void updateNode(JmmNode originalNode, JmmNode newNode) {
        JmmNode parent = originalNode.getParent();
        if (parent != null) {
            int index = parent.getChildren().indexOf(originalNode);
            parent.setChild(newNode, index);
        } else {
            System.out.println("ERROR: Parent is null");
        }
    }

    public boolean changed() {
        return hasChanged;
    }
}
