package pt.up.fe.comp2025.optimization;

import pt.up.fe.comp.jmm.analysis.JmmSemanticsResult;
import pt.up.fe.comp.jmm.ollir.JmmOptimization;
import pt.up.fe.comp.jmm.ollir.OllirResult;
import pt.up.fe.comp.jmm.report.Report;

import java.util.HashMap;
import java.util.List;

public class JmmOptimizationImpl implements JmmOptimization {

    @Override
    public OllirResult toOllir(JmmSemanticsResult semanticsResult) {

        var table = semanticsResult.getSymbolTable();
        var root = semanticsResult.getRootNode();

        // Create visitor that will generate the OLLIR code
        var visitor = new OllirGeneratorVisitor(table);

        // Visit the AST and obtain OLLIR code
        var ollirCode = visitor.visit(root, null);

        List<Report> reports = semanticsResult.getReports();

        //System.out.println("\nOLLIR:\n\n" + ollirCode);

        return new OllirResult(semanticsResult, ollirCode, reports);
    }

    @Override
    public JmmSemanticsResult optimize(JmmSemanticsResult semanticsResult) {
        if (semanticsResult.getConfig().getOrDefault("optimize", "false").equals("true")) {
            boolean changed;
            int iterations = 0;
            final int MAX_ITERATIONS = 5;

            do {
                changed = false;
                iterations++;

                OptimizerConstantPropagation optimizerCp = new OptimizerConstantPropagation(semanticsResult.getSymbolTable(), true);
                String cpResult = optimizerCp.visit(semanticsResult.getRootNode(), new HashMap<>());
                changed = changed || (cpResult != null && !cpResult.isEmpty() && cpResult.contains("modified"));

                OptimizerConstantFolding optimizerCf = new OptimizerConstantFolding(semanticsResult.getSymbolTable(), true);
                optimizerCf.visit(semanticsResult.getRootNode(), new HashMap<>());
                changed = changed || optimizerCf.changed();

                if (iterations == MAX_ITERATIONS || !changed) {
                    BooleanConditionEnforcer booleanEnforcer = new BooleanConditionEnforcer();
                    booleanEnforcer.visit(semanticsResult.getRootNode(), null);
                }

            } while (changed && iterations < MAX_ITERATIONS);
        }

        return semanticsResult;
    }

    @Override
    public OllirResult optimize(OllirResult ollirResult) {
        var config = ollirResult.getConfig();

        if (config.getOrDefault("registerAllocation", "-1").equals("-1")) {
            return ollirResult;
        }

        RegisterAllocationOptimizer registerAllocationOptimizer = new RegisterAllocationOptimizer(ollirResult);
        registerAllocationOptimizer.allocateRegisters();

        return ollirResult;
    }
}
