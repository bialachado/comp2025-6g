package pt.up.fe.comp2025.optimization;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.ast.AJmmVisitor;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.ast.JmmNodeImpl;
import pt.up.fe.comp2025.ast.Kind;

import java.util.HashMap;
import java.util.List;

/**
 * A classe OptimizerConstantPropagation implementa a optimização de Propagação de Constantes.
 * O objetivo é substituir variáveis por valores constantes conhecidos.
 */
public class OptimizerConstantPropagation extends AJmmVisitor<HashMap<String, JmmNode>, String> {
    private SymbolTable symbolTable;

    /**
     * Construtor da classe. Inicializa a tabela de símbolos.
     */
    public OptimizerConstantPropagation(SymbolTable table) {
        this.symbolTable = table;
    }

    /**
     * Método que constrói o visitante, associando tipos de nós do AST aos seus manipuladores.
     */
    @Override
    public void buildVisitor() {
        addVisit(Kind.METHOD_DECL, this::processMethodDeclaration);
        addVisit(Kind.ASSIGNMENT, this::processAssignment);
        addVisit(Kind.VAR_REF_EXPR, this::processVariableReference);
        addVisit(Kind.WHILE_STMT, this::processWhileStatement);
        addVisit(Kind.IF_STMT, this::processIfStatement);
        setDefaultVisit(this::processDefaultNode);
    }

    /**
     * Processa um nó padrão, visitando os filhos do nó.
     */
    private String processDefaultNode(JmmNode node, HashMap<String, JmmNode> contextMap) {
        List<JmmNode> children = node.getChildren();
        for (JmmNode child : children) {
            visit(child, contextMap);
        }
        return "";
    }

    /**
     * Processa a declaração de um método.
     */
    private String processMethodDeclaration(JmmNode node, HashMap<String, JmmNode> contextMap) {
        HashMap<String, JmmNode> methodContext = new HashMap<>();
        processDefaultNode(node, methodContext);
        return "";
    }

    /**
     * Processa uma atribuição. Se a expressão do lado direito for constante, armazena o valor na tabela de contexto.
     */
    private String processAssignment(JmmNode node, HashMap<String, JmmNode> contextMap) {
        JmmNode leftSide = node.getChild(0);
        JmmNode rightSide = node.getChild(1);

        visit(rightSide, contextMap);

        if (rightSide.isInstance(Kind.INTEGER_LITERAL) || rightSide.isInstance(Kind.BOOLEAN_LITERAL)) {
            contextMap.put(leftSide.get("name"), rightSide);
        }

        if (rightSide.isInstance(Kind.BINARY_EXPR)) {
            contextMap.remove(leftSide.get("name"));
        }

        return "";
    }

    /**
     * Processa uma referência a variável. Se a variável for constante, substitui a referência pelo valor constante.
     */
    public String processVariableReference(JmmNode node, HashMap<String, JmmNode> contextMap) {
        String variableName = node.get("name");
        if (contextMap.containsKey(variableName)) {
            JmmNode constantValue = contextMap.get(variableName);
            JmmNode newNode = new JmmNodeImpl(List.of(constantValue.getKind()));
            newNode.put("value", constantValue.get("value"));
            updateNode(node, newNode);
            return "modified";
        }
        return "";
    }

    /**
     * Processa uma instrução while. Visita a condição e o corpo do laço.
     */
    public String processWhileStatement(JmmNode node, HashMap<String, JmmNode> contextMap) {
        JmmNode condition = node.getChild(0);
        JmmNode body = node.getChild(1);
        visit(body, contextMap);
        visit(condition, contextMap);
        return "";
    }

    /**
     * Processa uma instrução if. Optimiza a condição e os blocos if/else.
     */
    public String processIfStatement(JmmNode node, HashMap<String, JmmNode> contextMap) {
        JmmNode condition = node.getChild(0);
        if (condition.isInstance(Kind.BINARY_EXPR)) {
            visit(condition, contextMap);
        }

        // Optimiza o bloco if
        JmmNode ifBlock = node.getChild(1);
        visit(ifBlock, contextMap);
        processBlockStatements(ifBlock, contextMap);

        // Optimiza o bloco else
        JmmNode elseBlock = node.getChild(2);
        visit(elseBlock, contextMap);
        processBlockStatements(elseBlock, contextMap);

        return "";
    }

    /**
     * Processa os statements dentro de um bloco (if/else).
     */
    private void processBlockStatements(JmmNode block, HashMap<String, JmmNode> contextMap) {
        for (JmmNode statement : block.getChildren()) {
            if (statement.isInstance(Kind.ASSIGNMENT)) {
                visit(statement, contextMap);
            }
        }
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
}
