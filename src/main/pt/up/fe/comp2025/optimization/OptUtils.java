package pt.up.fe.comp2025.optimization;

import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp2025.ast.TypeUtils;
import pt.up.fe.specs.util.collections.AccumulatorMap;
import pt.up.fe.specs.util.exceptions.NotImplementedException;

import static pt.up.fe.comp2025.ast.Kind.TYPE;

/**
 * Utility methods related to the optimization middle-end.
 */
public class OptUtils {


    private final AccumulatorMap<String> temporaries;

    private final TypeUtils types;

    private int labelCounter = 0; // campo novo

    public String nextLabel(String base) {
        return base + (labelCounter++);
    }

    public OptUtils(TypeUtils types) {
        this.types = types;
        this.temporaries = new AccumulatorMap<>();
    }


    public String nextTemp() {

        return nextTemp("tmp");
    }

    public String nextTemp(String prefix) {

        // Subtract 1 because the base is 1
        var nextTempNum = temporaries.add(prefix) - 1;

        return prefix + nextTempNum;
    }


    public String toOllirType(JmmNode typeNode) {

        TYPE.checkOrThrow(typeNode);

        return toOllirType(types.convertType(typeNode));
    }

    public String toOllirType(Type type) {
        String suffix;

        if (type.isArray()) {
            suffix = ".array" + toOllirType(new Type(type.getName(), false));
        } else {
            switch (type.getName()) {
                case "int" -> suffix = ".i32";
                case "boolean" -> suffix = ".bool";
                case "void" -> suffix = ".V";
                default -> suffix = "." + type.getName(); // para objetos/classes
            }
        }

        return suffix;
    }
    
    private String toOllirType(String typeName) {

        String type = "." + switch (typeName) {
            case "int" -> "i32";
            default -> throw new NotImplementedException(typeName);
        };

        return type;
    }


}
