import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.List;

public class MetodoGrafico {

    public static class Resultado {
        public List<Point2D.Double> vertices = new ArrayList<>();
        public Point2D.Double optimo = null;
        public double valorOptimo = Double.NaN;
        public String mensaje = "";
    }

    private List<PanelGrafico.Restric> restricciones;
    private double c1, c2; // coef objetivo

    public MetodoGrafico(List<PanelGrafico.Restric> restrs, double c1, double c2) {
        this.restricciones = restrs;
        this.c1 = c1;
        this.c2 = c2;
    }

    public Resultado resolver() {
        Resultado r = new Resultado();

        // 1) generar intersecciones par a par
        List<Point2D.Double> candidatas = new ArrayList<>();
        int m = restricciones.size();
        for (int i=0;i<m;i++) {
            for (int j=i+1;j<m;j++) {
                Point2D.Double p = interseccion(restricciones.get(i), restricciones.get(j));
                if (p != null && p.x >= -1e-9 && p.y >= -1e-9) candidatas.add(p);
            }
        }

        // 2) intersecciones con ejes (x=0 y y=0)
        for (PanelGrafico.Restric res : restricciones) {
            // Intersección con x=0 -> y = c/b (si b !=0)
            if (Math.abs(res.b) > 1e-12) {
                Point2D.Double py = new Point2D.Double(0.0, res.c / res.b);
                if (py.y >= -1e-9) candidatas.add(py);
            }
            // Intersección con y=0 -> x = c/a (si a !=0)
            if (Math.abs(res.a) > 1e-12) {
                Point2D.Double px = new Point2D.Double(res.c / res.a, 0.0);
                if (px.x >= -1e-9) candidatas.add(px);
            }
        }

        // 3) filtrar factibles (satisfacen todas las restricciones)
        List<Point2D.Double> factibles = new ArrayList<>();
        for (Point2D.Double p : candidatas) {
            if (esFactible(p)) {
                // Evitar duplicados (por cercanía)
                boolean dup = false;
                for (Point2D.Double q : factibles) {
                    if (Math.abs(q.x - p.x) < 1e-6 && Math.abs(q.y - p.y) < 1e-6) {
                        dup = true; break;
                    }
                }
                if (!dup) factibles.add(p);
            }
        }

        if (factibles.isEmpty()) {
            r.mensaje = "No existe región factible";
            return r;
        }

        // 4) elegir optimo (maximizar)
        double bestZ = Double.NEGATIVE_INFINITY;
        Point2D.Double bestP = null;
        for (Point2D.Double p : factibles) {
            double z = c1 * p.x + c2 * p.y;
            if (z > bestZ) {
                bestZ = z; bestP = p;
            }
        }

        r.vertices = factibles;
        r.optimo = bestP;
        r.valorOptimo = bestZ;
        r.mensaje = "Óptimo calculado";
        return r;
    }

    private boolean esFactible(Point2D.Double p) {
        double x = p.x, y = p.y;
        for (PanelGrafico.Restric r : restricciones) {
            double lhs = r.a * x + r.b * y;
            if (r.signo.equals("<=")) {
                if (lhs > r.c + 1e-9) return false;
            } else if (r.signo.equals(">=")) {
                if (lhs < r.c - 1e-9) return false;
            } else { // =
                if (Math.abs(lhs - r.c) > 1e-9) return false;
            }
        }
        return true;
    }

    private Point2D.Double interseccion(PanelGrafico.Restric r1, PanelGrafico.Restric r2) {
        // r1: a1 x + b1 y = c1
        double a1 = r1.a, b1 = r1.b, c1 = r1.c;
        double a2 = r2.a, b2 = r2.b, c2 = r2.c;
        double det = a1 * b2 - a2 * b1;
        if (Math.abs(det) < 1e-12) return null;
        double x = (c1 * b2 - c2 * b1) / det;
        double y = (a1 * c2 - a2 * c1) / det;
        return new Point2D.Double(x, y);
    }
}
