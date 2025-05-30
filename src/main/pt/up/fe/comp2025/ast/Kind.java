package pt.up.fe.comp2025.ast;

import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.specs.util.SpecsStrings;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Enum that mirrors the nodes that are supported by the AST.
 * <p>
 * This enum allows handling nodes in a safer and more flexible way
 * than using raw strings with the names of the nodes.
 */

/**
 * Mudar para por types específicos
 */
public enum Kind {
    PROGRAM,         // Root node of the AST (represents the program)
    IMPORT_DECL,     // Represents an import statement
    CLASS_DECL,      // Represents a class declaration
    VAR_DECL,        // Represents a variable declaration (fields and locals)
    TYPE,            // Represents a type (e.g., int, boolean, MyClass)
    METHOD_DECL,     // Represents a method declaration
    PARAM,           // Represents a parameter inside a method
    PARAMS,
    METHOD_CALL_EXPR, // Represents a method call expression
    STMT,            // Generic statement (general container for statements)
    RETURN_STMT,     // Return statement (e.g., return x;)
    EXPR,            // Generic expression node
    BINARY_EXPR,     // Binary expressions (e.g., a + b, a < b)
    INTEGER_LITERAL, // Integer literal (e.g., 42)
    BOOLEAN_LITERAL,
    VAR_REF_EXPR,    // Variable reference expression (e.g., x)
    ASSIGNMENT,
    ARRAY_ASSIGN,
    FUNC_EXPR,
    NEW_OBJECT,
    ARRAY_LITERAL,
    ARRAY_DECLARATION,
    ARRAY_SUBSCRIPT,
    NEGATION,
    OBJECT,
    PARENTHESES,
    IDENTIFIER,
    WHILE_STMT,
    IF_STMT,
    METHOD_HAS_RETURN,
    METHOD_DOES_NOT_HAVE_RETURN,
    STATIC_METHOD_CALL,
    EXPR_STMT,
    INT_ARRAY,
    INT_VARARGS,
    INT,
    BOOLEAN,
    CLASS_TYPE,
    BRACKETS,
    VAR_DECL_STMT;

    private final String name;

    /**
     * Constructor that converts the enum name into a camelCase format (e.g., "program" for "PROGRAM").
     */
    private Kind() {
        this.name = SpecsStrings.toCamelCase(name(), "_", true);
    }

    /**
     * Converts a string representation of a node name to the corresponding Kind enum value.
     *
     * @param kind The string representation of the kind.
     * @return The corresponding Kind enum.
     * @throws RuntimeException if no matching Kind is found.
     */
    public static Kind fromString(String kind) {
        for (Kind k : Kind.values()) {
            if (k.getNodeName().equals(kind)) {
                return k;
            }
        }
        throw new RuntimeException("Could not convert string '" + kind + "' to a Kind");
    }

    /**
     * Converts the given Kind(s) to their respective node names as a list of strings.
     *
     * @param firstKind  The first kind to convert.
     * @param otherKinds The other kinds to convert (optional).
     * @return A list of node names.
     */
    public static List<String> toNodeName(Kind firstKind, Kind... otherKinds) {
        var nodeNames = new ArrayList<String>();
        nodeNames.add(firstKind.getNodeName());

        for (Kind kind : otherKinds) {
            nodeNames.add(kind.getNodeName());
        }

        return nodeNames;
    }

    /**
     * Returns the camelCase node name for the enum value (e.g., "program").
     *
     * @return The node name as a string.
     */
    public String getNodeName() {
        return name;
    }

    @Override
    public String toString() {
        return getNodeName();
    }

    /**
     * Tests if the given JmmNode has the same kind as this type.
     *
     * @param node The node to check.
     * @return true if the node's kind matches this kind.
     */
    public boolean check(JmmNode node) {
        return node.isInstance(this);
    }

    /**
     * Performs a check on the node and throws an exception if the test fails.
     *
     * @param node The node to check.
     */
    public void checkOrThrow(JmmNode node) {
        if (!check(node)) {
            throw new RuntimeException("Node '" + node + "' is not a '" + getNodeName() + "'");
        }
    }

    /**
     * Tests whether the node matches any of the provided kinds.
     *
     * @param node        The node to check.
     * @param kindsToTest The kinds to test against.
     * @return true if the node matches any of the provided kinds, otherwise false.
     */
    public static boolean check(JmmNode node, Kind... kindsToTest) {
        for (Kind k : kindsToTest) {
            if (k.check(node)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Performs a check on the node and throws an exception if none of the provided kinds match.
     *
     * @param node        The node to check.
     * @param kindsToTest The kinds to test against.
     */
    public static void checkOrThrow(JmmNode node, Kind... kindsToTest) {
        if (!check(node, kindsToTest)) {
            throw new RuntimeException("Node '" + node + "' is not any of " + Arrays.asList(kindsToTest));
        }
    }
}
