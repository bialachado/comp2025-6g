package pt.up.fe.comp2025.optimization;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.ast.AJmmVisitor;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.ast.JmmNodeImpl;
import pt.up.fe.comp2025.ast.Kind;

import java.util.HashMap;
import java.util.List;

/**
 * A classe OptimizerConstantFolding implementa a optimização de Folding de Constantes.
 * O seu objetivo é substituir expressões constantes por valores literais no código.
 */
public class OptimizerConstantFolding extends AJmmVisitor<HashMap<String, JmmNode>, String> {

    private SymbolTable symbolTable;
    private boolean modified;

    /**
     * Construtor da classe. Inicializa a tabela de símbolos e a flag de modificação.
     */
    public OptimizerConstantFolding(SymbolTable table) {
        this.symbolTable = table;
        this.modified = false;
    }

    /**
     * Método para construir o visitante, associando tipos de nós do AST aos seus manipuladores.
     */
    @Override
    protected void buildVisitor() {
        addVisit(Kind.NEGATION, this::handleNegationExpression);
        addVisit(Kind.PARENTHESES, this::handleParenthesesExpression);
        addVisit(Kind.BINARY_EXPR, this::handleBinaryExpression);
        addVisit(Kind.ASSIGNMENT, this::handleAssignmentStatement);
        addVisit(Kind.WHILE_STMT, this::handleWhileStatement);
        setDefaultVisit(this::processDefaultNode);
    }

    /**
     * Visita um nó do AST e processa os seus filhos.
     */
    private String processDefaultNode(JmmNode node, HashMap<String, JmmNode> contextMap) {
        for (JmmNode child : node.getChildren()) {
            visit(child, contextMap);
        }
        return "";
    }

    /**
     * Processa uma expressão de negação. Substitui a expressão por um valor literal booleano.
     */
    private String handleNegationExpression(JmmNode node, HashMap<String, JmmNode> contextMap) {
        JmmNode operand = node.getChild(0);
        JmmNode parent = node.getParent();
        Integer index = node.getIndexOfSelf();
        JmmNode newNode = new JmmNodeImpl(List.of(Kind.BOOLEAN_LITERAL.toString()));

        if (operand.get("value").equals("true")) {
            newNode.put("value", "false");
        } else {
            newNode.put("value", "true");
        }

        parent.setChild(newNode, index);
        return "modified";
    }

    /**
     * Processa uma atribuição. Não realiza modificações no valor da atribuição.
     */
    private String handleAssignmentStatement(JmmNode node, HashMap<String, JmmNode> contextMap) {
        JmmNode value = node.getChild(1);
        visit(value, contextMap);
        return "";
    }

    /**
     * Processa uma expressão entre parênteses. Não realiza modificações.
     */
    private String handleParenthesesExpression(JmmNode node, HashMap<String, JmmNode> contextMap) {
        JmmNode operand = node.getChild(0);
        visit(operand, contextMap);
        return "";
    }

    /**
     * Processa uma expressão binária. Realiza a otimização de expressões constantes.
     */
    private String handleBinaryExpression(JmmNode node, HashMap<String, JmmNode> contextMap) {
        String operator = node.get("op");

        if (node.getChildren().size() != 2) {
            System.out.println("ERROR: Not a valid binary expression.");
            return "";
        }

        JmmNode leftOperand = node.getChild(0);
        JmmNode rightOperand = node.getChild(1);

        if (leftOperand.isInstance(Kind.BINARY_EXPR) || leftOperand.isInstance(Kind.PARENTHESES)) {
            visit(leftOperand, contextMap);
        }

        if (rightOperand.isInstance(Kind.BINARY_EXPR) || rightOperand.isInstance(Kind.PARENTHESES)) {
            visit(rightOperand, contextMap);
        }

        if ("&&".equals(operator) && leftOperand.isInstance(Kind.BOOLEAN_LITERAL) && rightOperand.isInstance(Kind.BOOLEAN_LITERAL)) {
            String result = "false";
            if ("true".equals(leftOperand.get("value")) && "true".equals(rightOperand.get("value"))) {
                result = "true";
            }

            JmmNode newNode = new JmmNodeImpl(List.of(Kind.BOOLEAN_LITERAL.toString()));
            newNode.put("value", result);
            updateNode(node, newNode);
            modified = true;
            return "modified";
        }

        if (leftOperand.isInstance(Kind.INTEGER_LITERAL) && rightOperand.isInstance(Kind.INTEGER_LITERAL)) {
            String leftValue = leftOperand.get("value");
            String rightValue = rightOperand.get("value");
            Integer leftInt = Integer.parseInt(leftValue);
            Integer rightInt = Integer.parseInt(rightValue);

            JmmNode newNode = null;

            switch (operator) {
                case "+":
                    newNode = new JmmNodeImpl(List.of(Kind.INTEGER_LITERAL.toString()));
                    newNode.put("value", String.valueOf(leftInt + rightInt));
                    break;
                case "-":
                    newNode = new JmmNodeImpl(List.of(Kind.INTEGER_LITERAL.toString()));
                    newNode.put("value", String.valueOf(leftInt - rightInt));
                    break;
                case "*":
                    newNode = new JmmNodeImpl(List.of(Kind.INTEGER_LITERAL.toString()));
                    newNode.put("value", String.valueOf(leftInt * rightInt));
                    break;
                case "/":
                    newNode = new JmmNodeImpl(List.of(Kind.INTEGER_LITERAL.toString()));
                    newNode.put("value", String.valueOf(leftInt / rightInt));
                    break;
                case "<":
                    newNode = new JmmNodeImpl(List.of(Kind.BOOLEAN_LITERAL.toString()));
                    newNode.put("value", leftInt < rightInt ? "true" : "false");
                    break;
                default:
                    System.out.println("ERROR: Unsupported operator.");
                    return "";
            }

            updateNode(node, newNode);
            modified = true;
            return "modified";
        }

        return "";
    }

    /**
     * Processa uma instrução while. Não realiza modificações.
     */
    private String handleWhileStatement(JmmNode node, HashMap<String, JmmNode> contextMap) {
        return "";
    }

    /**
     * Substitui um nó original por um novo nó na árvore.
     */
    private void updateNode(JmmNode originalNode, JmmNode newNode) {
        JmmNode parentStatement = originalNode.getParent();
        if (parentStatement != null) {
            List<JmmNode> siblings = parentStatement.getChildren();
            int index = siblings.indexOf(originalNode);
            parentStatement.setChild(newNode, index);
        } else {
            System.out.println("ERROR: Parent statement is null.");
        }
    }

    /**
     * Retorna se o código foi modificado durante a otimização.
     */
    public boolean changed() {
        return modified;
    }
}
