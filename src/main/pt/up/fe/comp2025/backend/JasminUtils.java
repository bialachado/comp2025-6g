package pt.up.fe.comp2025.backend;

import org.specs.comp.ollir.AccessModifier;
import org.specs.comp.ollir.Method;
import pt.up.fe.comp.jmm.ollir.OllirResult;

public class JasminUtils {

    private final OllirResult ollirResult;

    public JasminUtils(OllirResult ollirResult) {
        // Can be useful to have if you expand this class with more methods
        this.ollirResult = ollirResult;
    }

    public String getModifier(AccessModifier accessModifier) {
        return accessModifier != AccessModifier.DEFAULT ?
                accessModifier.name().toLowerCase() + " " :
                "";
    }

    // Returns Jasmin type descriptor for a given OLLIR typ

    // Returns the number of local variables (including params and 'this')
    public int getNumLocals(Method method) {
        // +1 for 'this' if not static
        return method.getVarTable().size();
    }

    // Returns a conservative estimate for max stack size
    public int getMaxStack(Method method) {
        // For simplicity, return 4 (enough for most simple methods)
        // For a real implementation, analyze instructions
        return 4;
    }
}
