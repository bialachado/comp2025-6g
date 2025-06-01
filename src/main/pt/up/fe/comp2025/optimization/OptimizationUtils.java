package pt.up.fe.comp2025.optimization;

import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp2025.ast.TypeUtils;
import pt.up.fe.specs.util.collections.AccumulatorMap;

import static pt.up.fe.comp2025.ast.Kind.TYPE;

/**
 * Utility class for optimization-related tasks.
 * Provides methods for generating labels, temporary variables, and converting types.
 */
public class OptimizationUtils {
    private final AccumulatorMap<String> temporaries;
    private final TypeUtils types;
    private int labelCounter = 0;

    public OptimizationUtils(TypeUtils types) {
        this.types = types;
        this.temporaries = new AccumulatorMap<>();
    }

    public String generateNextLabel(String base) {
        return base + (labelCounter++);
    }

    public String generateNextTemp() {
        return generateNextTemp("tmp");
    }

    public String generateNextTemp(String prefix) {
        // Subtract 1 because the base is 1
        var nextTempNum = temporaries.add(prefix) - 1;
        return prefix + nextTempNum;
    }

    public String convertToOllirType(JmmNode typeNode) {
        TYPE.checkOrThrow(typeNode);
        return convertToOllirType(types.convertType(typeNode));
    }

    public String convertToOllirType(Type type) {
        if (type.isArray()) {
            return ".array" + convertToOllirType(type.getName());
        } else {
            return convertToOllirType(type.getName());
        }
    }

    private String convertToOllirType(String typeName) {
        String type = "." + switch (typeName) {
            case "int" -> "i32";
            case "boolean" -> "bool";
            case "void" -> "V";
            default -> typeName;
        };
        return type;
    }
}
