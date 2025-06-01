package pt.up.fe.comp2025.backend;

import pt.up.fe.comp.jmm.jasmin.JasminBackend;
import pt.up.fe.comp.jmm.jasmin.JasminResult;
import pt.up.fe.comp.jmm.ollir.OllirResult;
import pt.up.fe.comp2025.optimization.JasminOptimizer;

/**
 * Implementation of the JasminBackend interface that converts OLLIR code to Jasmin code.
 * It uses a JasminGenerator to build the Jasmin code and applies optimizations using JasminOptimizer.
 */
public class JasminBackendImpl implements JasminBackend {

    @Override
    public JasminResult toJasmin(OllirResult ollirResult) {

        //System.out.println("Converting OLLIR to Jasmin:\n" + ollirResult.getOllirCode());

        var jasminGenerator = new JasminGenerator(ollirResult);
        var jasminCode = jasminGenerator.build();

        // Apply optimizations
        JasminOptimizer jasminOptimizer = new JasminOptimizer();
        jasminCode = jasminOptimizer.optimize(jasminCode);


        return new JasminResult(ollirResult, jasminCode, jasminGenerator.getReports());
    }

}
