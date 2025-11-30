import java.util.ArrayList;
import java.util.List;

public class Simplex {

    private String tipo;
    private int numVariables, numRestricciones;
    private double[] coefObjetivo;
    private double[][] A;
    private String[] signos;
    private double[] terminosIndependientes;

    private double[] solucionOptima;
    private double[] holguras;
    private double[] preciosSombra;

    public List<TablaSimplex> tablas; // Para iteraciones

    public Simplex(String tipo, int numVariables, int numRestricciones,
                   double[] coefObjetivo, double[][] A, String[] signos, double[] b) {
        this.tipo = tipo;
        this.numVariables = numVariables;
        this.numRestricciones = numRestricciones;
        this.coefObjetivo = coefObjetivo;
        this.A = A;
        this.signos = signos;
        this.terminosIndependientes = b;

        this.solucionOptima = new double[numVariables];
        this.holguras = new double[numRestricciones];
        this.preciosSombra = new double[numRestricciones];

        this.tablas = new ArrayList<>();
    }

    public void resolver() {
        // --- Transformar restricciones <= a forma estándar agregando variables de holgura ---
        int totalVars = numVariables + numRestricciones;
        double[][] tabla = new double[numRestricciones + 1][totalVars + 1]; // +1 para RHS

        // Llenar coeficientes
        for (int i = 0; i < numRestricciones; i++) {
            for (int j = 0; j < numVariables; j++) {
                tabla[i][j] = A[i][j];
            }
            tabla[i][numVariables + i] = 1; // variable de holgura
            tabla[i][totalVars] = terminosIndependientes[i]; // RHS
        }

        // Fila Z
        for (int j = 0; j < numVariables; j++) {
            tabla[numRestricciones][j] = tipo.equals("max") ? -coefObjetivo[j] : coefObjetivo[j];
        }

        // Guardar primera tabla
        tablas.add(new TablaSimplex(tabla));

        // --- Método Simplex básico ---
        while (true) {
            int colPivot = -1;
            double min = 0;
            // Elegir columna pivot (coeficiente más negativo en Z)
            for (int j = 0; j < totalVars; j++) {
                if (tabla[numRestricciones][j] < min) {
                    min = tabla[numRestricciones][j];
                    colPivot = j;
                }
            }
            if (colPivot == -1) break; // óptimo

            // Elegir fila pivot (RHS / coeficientes positivos)
            int filaPivot = -1;
            double minRatio = Double.MAX_VALUE;
            for (int i = 0; i < numRestricciones; i++) {
                if (tabla[i][colPivot] > 0) {
                    double ratio = tabla[i][totalVars] / tabla[i][colPivot];
                    if (ratio < minRatio) {
                        minRatio = ratio;
                        filaPivot = i;
                    }
                }
            }

            if (filaPivot == -1) break; // problema ilimitado

            // --- Pivotar ---
            double pivot = tabla[filaPivot][colPivot];
            for (int j = 0; j <= totalVars; j++) tabla[filaPivot][j] /= pivot;

            for (int i = 0; i <= numRestricciones; i++) {
                if (i != filaPivot) {
                    double factor = tabla[i][colPivot];
                    for (int j = 0; j <= totalVars; j++) {
                        tabla[i][j] -= factor * tabla[filaPivot][j];
                    }
                }
            }

            tablas.add(new TablaSimplex(clonarTabla(tabla)));
        }

        // --- Extraer solución ---
        for (int j = 0; j < numVariables; j++) {
            double val = 0;
            boolean encontrado = false;
            for (int i = 0; i < numRestricciones; i++) {
                if (tabla[i][j] == 1) {
                    boolean soloUno = true;
                    for (int k = 0; k < numRestricciones; k++) {
                        if (k != i && tabla[k][j] != 0) {
                            soloUno = false;
                            break;
                        }
                    }
                    if (soloUno) {
                        val = tabla[i][totalVars];
                        encontrado = true;
                        break;
                    }
                }
            }
            solucionOptima[j] = encontrado ? val : 0;
        }

        // --- Holguras ---
        for (int i = 0; i < numRestricciones; i++) {
            holguras[i] = tabla[i][numVariables + i]; // variable de holgura
        }

        // --- Precios sombra ---
        for (int i = 0; i < numRestricciones; i++) {
            preciosSombra[i] = tabla[numRestricciones][numVariables + i] * -1; // por convención
        }
    }

    private double[][] clonarTabla(double[][] original) {
        double[][] c = new double[original.length][original[0].length];
        for (int i = 0; i < original.length; i++) {
            System.arraycopy(original[i], 0, c[i], 0, original[i].length);
        }
        return c;
    }

    // ========================= GETTERS ==========================
    public double[] getSolucionOptima() { return solucionOptima; }
    public double[] getHolguras() { return holguras; }
    public double[] getPreciosSombra() { return preciosSombra; }
    public double[] getCoefObjetivo() { return coefObjetivo; }
    public String[] getSignosRestricciones() { return signos; }
    public double[] getTerminosIndependientes() { return terminosIndependientes; }
    public int getNumVariables() { return numVariables; }
    public int getNumRestricciones() { return numRestricciones; }
    public List<TablaSimplex> getTablas() { return tablas; }

    public static class TablaSimplex {
        public double[][] tabla;
        public TablaSimplex(double[][] tabla) { this.tabla = tabla; }
    }
}
