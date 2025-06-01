package pt.up.fe.comp2025.optimization;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.ast.AJmmVisitor;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.ast.JmmNodeImpl;
import pt.up.fe.comp2025.ast.Kind;

import java.util.HashMap;
import java.util.List;

/**
 * Optimizer for constant propagation in the AST.
 * This optimization replaces variable references with their constant values
 * when possible, and simplifies expressions accordingly.
 */
public class OptimizerConstantPropagation extends AJmmVisitor<HashMap<String, JmmNode>, String> {
    private SymbolTable symbolTable;
    private boolean destructive;

    public OptimizerConstantPropagation(SymbolTable table, boolean destructive) {
        this.symbolTable = table;
        this.destructive = destructive;
    }

    @Override
    public void buildVisitor() {
        addVisit(Kind.METHOD_DECL, this::processMethodDeclaration);
        addVisit(Kind.ASSIGNMENT, this::processAssignment);
        addVisit(Kind.VAR_REF_EXPR, this::processVariableReference);
        addVisit(Kind.WHILE_STMT, this::processWhileStatement);
        addVisit(Kind.IF_STMT, this::processIfStatement);
        setDefaultVisit(this::processDefaultNode);
    }

    private String processDefaultNode(JmmNode node, HashMap<String, JmmNode> contextMap) {
        for (JmmNode child : node.getChildren()) {
            visit(child, contextMap);
        }
        return "";
    }

    private String processMethodDeclaration(JmmNode node, HashMap<String, JmmNode> contextMap) {
        HashMap<String, JmmNode> methodContext = new HashMap<>();
        processDefaultNode(node, methodContext);
        return "";
    }

    private String processAssignment(JmmNode node, HashMap<String, JmmNode> contextMap) {
        JmmNode leftSide = node.getChild(0);
        JmmNode rightSide = node.getChild(1);

        visit(rightSide, contextMap);

        if (rightSide.isInstance(Kind.INTEGER_LITERAL) || rightSide.isInstance(Kind.BOOLEAN_LITERAL)) {
            contextMap.put(leftSide.get("name"), rightSide);
        } else {
            // Se for uma expressão que não é literal, remove do contexto, pois não é constante
            contextMap.remove(leftSide.get("name"));
        }

        return "";
    }

    public String processVariableReference(JmmNode node, HashMap<String, JmmNode> contextMap) {
        String variableName = node.get("name");
        if (contextMap.containsKey(variableName)) {
            JmmNode constantValue = contextMap.get(variableName);

            if (destructive) {
                // Substitui o nó na AST por literal apenas se modo destrutivo estiver ativo
                JmmNode newNode = new JmmNodeImpl(List.of(constantValue.getKind()));
                newNode.put("value", constantValue.get("value"));

                // Se for boolean, adicione também o atributo de tipo, se necessário
                if (constantValue.isInstance(Kind.BOOLEAN_LITERAL)) {
                    newNode.put("type", "boolean");
                } else if (constantValue.isInstance(Kind.INTEGER_LITERAL)) {
                    newNode.put("type", "int");
                }
                updateNode(node, newNode);
                return "modified";
            }
        }
        return "";
    }

    private String processWhileStatement(JmmNode node, HashMap<String, JmmNode> contextMap) {
        JmmNode condition = node.getChild(0);
        visit(condition, contextMap); // Propagate constants into the condition's sub-expressions

        // Fetch the condition node from the AST again, as 'visit' might have replaced it
        // (e.g., if the condition was a simple VarRefExpr that got replaced by a Literal).
        JmmNode currentConditionInAST = node.getChild(0);

        // If constant propagation resulted in the condition itself becoming an IntegerLiteral,
        // convert it to a BooleanLiteral.
        if (currentConditionInAST.isInstance(Kind.INTEGER_LITERAL)) {
            String value = currentConditionInAST.get("value");
            JmmNode boolNode = new JmmNodeImpl(java.util.Collections.singletonList(Kind.BOOLEAN_LITERAL.name()));
            boolNode.put("value", value.equals("0") ? "false" : "true");
            boolNode.put("type", "boolean");
            updateNode(currentConditionInAST, boolNode); // Update the AST
        }
        // Complex expressions (e.g., BinaryExpr that became '0 < 3') are left for OptimizerConstantFolding.

        JmmNode body = node.getChild(1);
        visit(body, contextMap);
        return "";
    }

    private String processIfStatement(JmmNode node, HashMap<String, JmmNode> contextMap) {
        JmmNode condition = node.getChild(0);
        visit(condition, contextMap); // Propagate constants into the condition's sub-expressions

        JmmNode currentConditionInAST = node.getChild(0);

        if (currentConditionInAST.isInstance(Kind.INTEGER_LITERAL)) {
            String value = currentConditionInAST.get("value");
            JmmNode boolNode = new JmmNodeImpl(java.util.Collections.singletonList(Kind.BOOLEAN_LITERAL.name()));
            boolNode.put("value", value.equals("0") ? "false" : "true");
            boolNode.put("type", "boolean");
            updateNode(currentConditionInAST, boolNode);
        }
        // Complex expressions are left for OptimizerConstantFolding.

        JmmNode ifBlock = node.getChild(1);
        visit(ifBlock, contextMap);
        processBlockStatements(ifBlock, contextMap);

        JmmNode elseBlock = node.getChild(2);
        visit(elseBlock, contextMap);
        processBlockStatements(elseBlock, contextMap);

        return "";
    }

    private void processBlockStatements(JmmNode block, HashMap<String, JmmNode> contextMap) {
        for (JmmNode statement : block.getChildren()) {
            if (statement.isInstance(Kind.ASSIGNMENT)) {
                visit(statement, contextMap);
            }
        }
    }

    private void updateNode(JmmNode originalNode, JmmNode newNode) {
        JmmNode parentStatement = originalNode.getParent();
        if (parentStatement != null) {
            int index = parentStatement.getChildren().indexOf(originalNode);
            parentStatement.setChild(newNode, index);
        } else {
            System.out.println("ERROR: Parent statement is null.");
        }
    }
}
