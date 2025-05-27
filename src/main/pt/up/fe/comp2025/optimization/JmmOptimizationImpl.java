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
            OptimizerConstantPropagation optimizerCp;
            OptimizerConstantFolding optimizerCf;
            String postCpResult, postCfResult;

            do {
                optimizerCp = new OptimizerConstantPropagation(semanticsResult.getSymbolTable(), true);
                optimizerCf = new OptimizerConstantFolding(semanticsResult.getSymbolTable(), true);

                postCpResult = optimizerCp.visit(semanticsResult.getRootNode(), new HashMap<>());

                postCfResult = optimizerCf.visit(semanticsResult.getRootNode(), new HashMap<>());

            } while (optimizerCf.changed() || postCpResult.equals("changed"));
        }

        return semanticsResult;
    }

    @Override
    public OllirResult optimize(OllirResult ollirResult) {
        var config = ollirResult.getConfig();

        // Check if register allocation is enabled
        if (config.getOrDefault("registerAllocation", "-1").equals("-1")){
            return ollirResult;
        }

        RegisterAllocationOpt registerAllocationOpt = new RegisterAllocationOpt(ollirResult);
        registerAllocationOpt.allocateRegisters();

        return ollirResult;
    }
}
