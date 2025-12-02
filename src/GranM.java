import java.util.ArrayList;
import java.util.List;

/**
 * Implementación del método de la Gran M para problemas de PL.
 * Compatible con el PanelSimplex ya existente.
 */
public class GranM {

    private double[][] tabla;
    private int numRestr;
    private int numVars;
    private boolean esMax;
    private List<double[][]> iteraciones = new ArrayList<>();

    private static final double M = 1_000_000; // valor suficientemente grande

    public GranM(double[][] A, String[] signos, double[] b, double[] c, boolean esMax) {
        this.numRestr = A.length;
        this.numVars = A[0].length;
        this.esMax = esMax;

        construirTabla(A, signos, b, c);
    }

    /** Devuelve todas las iteraciones (para mostrar en la interfaz) */
    public List<double[][]> getIteraciones() {
        return iteraciones;
    }

    /** Devuelve la última tabla (óptimo) */
    public double[][] getTablaFinal() {
        return tabla;
    }

    /** --------------------------
     *  CONSTRUIR TABLA INICIAL
     *  -------------------------- */
    private void construirTabla(double[][] A, String[] signos, double[] b, double[] c) {

        int columnas = numVars + numRestr + contarArtificiales(signos) + 1;
        tabla = new double[numRestr + 1][columnas];

        int colHolg = numVars;
        int colArt = numVars + numRestr;

        // --------- LLENAR RESTICCIONES ----------
        for (int i = 0; i < numRestr; i++) {

            // coeficientes de x
            for (int j = 0; j < numVars; j++) {
                tabla[i][j] = A[i][j];
            }

            if (signos[i].equals("<=")) {
                tabla[i][colHolg + i] = 1;     // variable de holgura
            } 
            else if (signos[i].equals(">=")) {
                tabla[i][colHolg + i] = -1;    // excedente
                tabla[i][colArt] = 1;          // artificial
                colArt++;
            } 
            else { // "="
                tabla[i][colArt] = 1;          // artificial
                colArt++;
            }

            tabla[i][tabla[0].length - 1] = b[i];
        }

        // ---------- FUNCIÓN OBJETIVO ------------
        for (int j = 0; j < numVars; j++) {
            tabla[numRestr][j] = esMax ? -c[j] : c[j];
        }

        // Agregar penalizaciones M por las artificiales
        int k = numVars + numRestr;
        for (int i = 0; i < numRestr; i++) {
            if (tieneArtificial(signos[i])) {
                tabla[numRestr][k] = M;
                k++;
            }
        }

        iteraciones.add(clonar(tabla));
    }

    private boolean tieneArtificial(String signo) {
        return signo.equals(">=") || signo.equals("=");
    }

    private int contarArtificiales(String[] signos) {
        int c = 0;
        for (String s : signos) {
            if (tieneArtificial(s)) c++;
        }
        return c;
    }

    /** --------------------------
     *     PROCESO SIMPLEX
     *  -------------------------- */
    public void resolver() {

        while (true) {
            int pivCol = columnaPivote();
            if (pivCol == -1) break;

            int pivFil = filaPivote(pivCol);
            if (pivFil == -1) break;

            pivotear(pivFil, pivCol);
            iteraciones.add(clonar(tabla));
        }
    }

    private int columnaPivote() {
        int z = numRestr;
        int col = -1;
        double min = 0;

        for (int j = 0; j < tabla[0].length - 1; j++) {
            if (tabla[z][j] < min) {
                min = tabla[z][j];
                col = j;
            }
        }
        return col;
    }

    private int filaPivote(int col) {
        double min = Double.POSITIVE_INFINITY;
        int piv = -1;

        for (int i = 0; i < numRestr; i++) {
            if (tabla[i][col] > 1e-10) {
                double ratio = tabla[i][tabla[0].length - 1] / tabla[i][col];
                if (ratio < min) {
                    min = ratio;
                    piv = i;
                }
            }
        }
        return piv;
    }

    private void pivotear(int f, int c) {
        double piv = tabla[f][c];

        // Normalizar fila pivote
        for (int j = 0; j < tabla[0].length; j++) {
            tabla[f][j] /= piv;
        }

        // Eliminar columna pivote
        for (int i = 0; i < tabla.length; i++) {
            if (i != f) {
                double factor = tabla[i][c];
                for (int j = 0; j < tabla[0].length; j++) {
                    tabla[i][j] -= factor * tabla[f][j];
                }
            }
        }
    }

    /** Clonar tabla (para guardar iteraciones) */
    private double[][] clonar(double[][] t) {
        double[][] r = new double[t.length][t[0].length];
        for (int i = 0; i < t.length; i++)
            System.arraycopy(t[i], 0, r[i], 0, t[i].length);
        return r;
    }
}
