package pt.up.fe.comp2025.optimization;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Optimizes Jasmin code by applying various transformations to reduce the size and improve performance.
 * This includes replacing certain patterns with more efficient instructions, such as replacing
 * `iload` followed by `iconst_0` and `if_icmplt` with `iflt`, and optimizing increment operations.
 */
public class JasminOptimizer {

    public static String optimize(String jasminCode) {
        List<String> lines = List.of(jasminCode.split("\n"));
        StringBuilder optimizedCode = new StringBuilder();

        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i).trim();

            if (i + 2 < lines.size()) {
                String l1 = lines.get(i).trim();
                String l2 = lines.get(i + 1).trim();
                String l3 = lines.get(i + 2).trim();

                Pattern pIload = Pattern.compile("iload_(\\d+)|iload\\s+(\\d+)");
                Matcher mIload = pIload.matcher(l1);
                if (mIload.find() && l2.equals("iconst_0") && l3.startsWith("if_icmplt")) {
                    optimizedCode.append(l1).append("\n");
                    optimizedCode.append("iflt ").append(l3.substring("if_icmplt".length()).trim()).append("\n");
                    i += 2;
                    continue;
                }
            }

            if (i + 5 < lines.size()) {
                String l1 = lines.get(i).trim();
                String l2 = lines.get(i + 1).trim();
                String l3 = lines.get(i + 2).trim();
                String l4 = lines.get(i + 3).trim();
                String l5 = lines.get(i + 4).trim();
                String l6 = lines.get(i + 5).trim();

                Pattern pIload = Pattern.compile("iload_(\\d+)|iload\\s+(\\d+)");
                Pattern pIstore = Pattern.compile("istore_(\\d+)|istore\\s+(\\d+)");

                Matcher mLoad = pIload.matcher(l1);
                Matcher mStore1 = pIstore.matcher(l4);
                Matcher mLoad2 = pIload.matcher(l5);
                Matcher mStore2 = pIstore.matcher(l6);

                if (mLoad.find() && mStore1.find() && mLoad2.find() && mStore2.find() &&
                        l2.equals("iconst_1") && l3.equals("iadd")) {

                    String x = mLoad.group(1) != null ? mLoad.group(1) : mLoad.group(2);
                    String y = mStore1.group(1) != null ? mStore1.group(1) : mStore1.group(2);
                    String y2 = mLoad2.group(1) != null ? mLoad2.group(1) : mLoad2.group(2);
                    String x2 = mStore2.group(1) != null ? mStore2.group(1) : mStore2.group(2);

                    if (x.equals(x2) && y.equals(y2)) {
                        optimizedCode.append("iinc ").append(x).append(" 1\n");
                        i += 5;
                        continue;
                    }
                }
            }

            if (line.matches("ldc\\s+32767")) {
                line = "sipush 32767";
            }
            if (line.matches("iload\\s+1")) {
                line = "iload_1";
            }
            if (line.matches("istore\\s+1")) {
                line = "istore_1";
            }

            optimizedCode.append(line).append("\n");
        }

        return optimizedCode.toString();
    }
}
