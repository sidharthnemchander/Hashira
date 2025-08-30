import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class Task {
    private static BigInteger[] solvePolynomial(BigInteger[] xValues, BigInteger[] yValues) {
        int degree = xValues.length;
        BigInteger[][] matrix = new BigInteger[degree][degree + 1];

        for (int row = 0; row < degree; row++) {
            BigInteger power = BigInteger.ONE;
            for (int col = 0; col < degree; col++) {
                matrix[row][col] = power;
                power = power.multiply(xValues[row]);
            }
            matrix[row][degree] = yValues[row];
        }

        for (int pivot = 0; pivot < degree; pivot++) {
            int maxRow = pivot;
            for (int row = pivot; row < degree; row++) {
                if (!matrix[row][pivot].equals(BigInteger.ZERO)) {
                    maxRow = row;
                    break;
                }
            }
            if (matrix[maxRow][pivot].equals(BigInteger.ZERO)) return null;

            BigInteger[] temp = matrix[pivot];
            matrix[pivot] = matrix[maxRow];
            matrix[maxRow] = temp;

            BigInteger divisor = matrix[pivot][pivot];
            for (int col = pivot; col <= degree; col++)
                matrix[pivot][col] = matrix[pivot][col].divide(divisor);

            for (int row = 0; row < degree; row++) {
                if (row != pivot) {
                    BigInteger factor = matrix[row][pivot];
                    for (int col = pivot; col <= degree; col++) {
                        matrix[row][col] = matrix[row][col].subtract(factor.multiply(matrix[pivot][col]));
                    }
                }
            }
        }

        BigInteger[] coefficients = new BigInteger[degree];
        for (int i = 0; i < degree; i++) coefficients[i] = matrix[i][degree];
        return coefficients;
    }

    private static BigInteger evaluatePolynomial(BigInteger[] coefficients, BigInteger x) {
        BigInteger result = BigInteger.ZERO, power = BigInteger.ONE;
        for (BigInteger coef : coefficients) {
            result = result.add(coef.multiply(power));
            power = power.multiply(x);
        }
        return result;
    }

    private static BigInteger convertValue(String baseStr, String valStr) {
        int base = Integer.parseInt(baseStr);
        return new BigInteger(valStr, base);
    }

    private static String readFile(String filename) throws IOException {
        StringBuilder sb = new StringBuilder();
        try (BufferedReader br = new BufferedReader(new FileReader(filename))) {
            String line;
            while ((line = br.readLine()) != null) sb.append(line.trim());
        }
        return sb.toString();
    }

    private static Map<String, Map<String, String>> parseJson(String filename) throws IOException {
        String json = readFile(filename);
        json = json.trim();
        if (json.startsWith("{")) json = json.substring(1);
        if (json.endsWith("}")) json = json.substring(0, json.length() - 1);

        String[] entries = json.split("},");
        Map<String, Map<String, String>> data = new HashMap<>();

        for (String entry : entries) {
            entry = entry.trim();
            if (!entry.endsWith("}")) entry = entry + "}";
            int keyStart = entry.indexOf("\"");
            int keyEnd = entry.indexOf("\":");
            String key = entry.substring(keyStart + 1, keyEnd);

            String valueContent = entry.substring(keyEnd + 2).trim();
            if (valueContent.startsWith("{")) valueContent = valueContent.substring(1);
            if (valueContent.endsWith("}")) valueContent = valueContent.substring(0, valueContent.length() - 1);

            Map<String, String> innerMap = new HashMap<>();
            String[] pairs = valueContent.split(",");
            for (String pair : pairs) {
                pair = pair.trim();
                if (!pair.contains(":")) continue;
                String[] kv = pair.split(":");
                String k = kv[0].replace("\"", "").trim();
                String v = kv[1].replace("\"", "").trim();
                innerMap.put(k, v);
            }
            data.put(key, innerMap);
        }
        return data;
    }

    public static void main(String[] args) {
        if (args.length != 1) {
            System.out.println("Usage: java task <input.json>");
            return;
        }

        try {
            Map<String, Map<String, String>> json = parseJson(args[0]);
            int requiredShares = Integer.parseInt(json.get("keys").get("k"));

            List<BigInteger> xValuesList = new ArrayList<>();
            List<BigInteger> yValuesList = new ArrayList<>();

            for (String key : json.keySet()) {
                if (key.equals("keys")) continue;
                Map<String, String> point = json.get(key);
                String base = point.get("base");
                String value = point.get("value");
                BigInteger x = new BigInteger(key);
                BigInteger y = convertValue(base, value);
                xValuesList.add(x);
                yValuesList.add(y);
            }

            int n = xValuesList.size();
            BigInteger[] xAll = xValuesList.toArray(new BigInteger[0]);
            BigInteger[] yAll = yValuesList.toArray(new BigInteger[0]);

            int[] combination = new int[requiredShares];
            for (int i = 0; i < requiredShares; i++) combination[i] = i;

            BigInteger[] bestCoefficients = null;
            Set<BigInteger> bestValidPoints = new HashSet<>();
            int bestMatchCount = -1;

            while (true) {
                BigInteger[] xSubset = new BigInteger[requiredShares];
                BigInteger[] ySubset = new BigInteger[requiredShares];
                for (int i = 0; i < requiredShares; i++) {
                    xSubset[i] = xAll[combination[i]];
                    ySubset[i] = yAll[combination[i]];
                }

                BigInteger[] coefficients = solvePolynomial(xSubset, ySubset);
                if (coefficients != null) {
                    Set<BigInteger> currentValidPoints = new HashSet<>();
                    int matchCount = 0;

                    for (int i = 0; i < n; i++) {
                        BigInteger predicted = evaluatePolynomial(coefficients, xAll[i]);
                        if (predicted.equals(yAll[i])) {
                            matchCount++;
                            currentValidPoints.add(xAll[i]);
                        }
                    }

                    if (matchCount > bestMatchCount) {
                        bestMatchCount = matchCount;
                        bestCoefficients = coefficients;
                        bestValidPoints = currentValidPoints;
                    }
                }

                int t = requiredShares - 1;
                while (t >= 0 && combination[t] == t + n - requiredShares) t--;
                if (t < 0) break;
                combination[t]++;
                for (int i = t + 1; i < requiredShares; i++) combination[i] = combination[i - 1] + 1;
            }

            List<BigInteger> fakePoints = new ArrayList<>();
            for (BigInteger x : xAll) if (!bestValidPoints.contains(x)) fakePoints.add(x);

            if (bestCoefficients != null) {
                System.out.println("Polynomial Coefficients: " + Arrays.toString(bestCoefficients));
                System.out.println("Valid Points (x-values): " + bestValidPoints);
                System.out.println("Fake Points (x-values): " + fakePoints);
                System.out.println();
                System.out.println("The secret: " + bestCoefficients[0]);
            } else {
                System.out.println("Could not find a consistent polynomial.");
            }
            
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}