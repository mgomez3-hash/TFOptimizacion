import javax.swing.*;
import java.awt.*;
import java.awt.geom.*;
import java.util.ArrayList;
import java.util.List;

public class PanelGrafico extends JPanel {
    private JTextArea areaRestr;
    private JTextField txtCoefObj;
    private JButton btnDibujar;
    private DibujarPlano plano;
    private JTextArea areaSalida; // salida de texto

    public PanelGrafico() {
        setLayout(new BorderLayout(8,8));
        JPanel top = new JPanel(new BorderLayout(6,6));

        areaRestr = new JTextArea(6,60);
        areaRestr.setBorder(BorderFactory.createTitledBorder("<html>Restricciones (2 variables). Una por línea:<br>a b signo(<=,>=,=) c<br>Ejemplo:<br>2 1 <= 18</html>"));
        txtCoefObj = new JTextField("3 2");

        JPanel form = new JPanel(new FlowLayout(FlowLayout.LEFT,6,6));
        form.add(new JLabel("Coef. función objetivo (a b):"));
        form.add(txtCoefObj);

        btnDibujar = new JButton("Dibujar y resolver");
        form.add(btnDibujar);

        top.add(form, BorderLayout.NORTH);
        top.add(new JScrollPane(areaRestr), BorderLayout.CENTER);

        add(top, BorderLayout.NORTH);

        plano = new DibujarPlano();
        add(plano, BorderLayout.CENTER);

        areaSalida = new JTextArea(6,60);
        areaSalida.setEditable(false);
        areaSalida.setBorder(BorderFactory.createTitledBorder("Salida (puntos factibles y óptimo)"));
        add(new JScrollPane(areaSalida), BorderLayout.SOUTH);

        btnDibujar.addActionListener(e -> procesarGrafico());
    }

    private void procesarGrafico() {
        try {
            String[] coef = txtCoefObj.getText().trim().split("\\s+");
            if (coef.length < 2) { JOptionPane.showMessageDialog(this, "Coeficientes inválidos"); return; }
            double aObj = Double.parseDouble(coef[0]);
            double bObj = Double.parseDouble(coef[1]);

            String[] lineas = areaRestr.getText().trim().split("\\n");
            List<Restric> restrs = new ArrayList<>();
            for (String l : lineas) {
                if (l.trim().isEmpty()) continue;
                String[] p = l.trim().split("\\s+");
                if (p.length < 4) { JOptionPane.showMessageDialog(this, "Formato incorrecto en: " + l); return; }
                double a = Double.parseDouble(p[0]);
                double b = Double.parseDouble(p[1]);
                String s = p[2];
                double c = Double.parseDouble(p[3]);
                if (!(s.equals("<=") || s.equals(">=") || s.equals("="))) { JOptionPane.showMessageDialog(this, "Signo inválido en: " + l); return; }
                restrs.add(new Restric(a,b,s,c));
            }

            MetodoGrafico mg = new MetodoGrafico(restrs, aObj, bObj);
            MetodoGrafico.Resultado r = mg.resolver();
            plano.setResultado(r, restrs);
            plano.repaint();

            // mostrar texto en la salida
            StringBuilder sb = new StringBuilder();
            sb.append("=== PUNTOS FACTIBLES ===\n");
            for (Point2D.Double p : r.vertices) {
                double z = aObj * p.x + bObj * p.y;
                sb.append(String.format("(%.4f, %.4f) -> Z = %.4f\n", p.x, p.y, z));
            }
            sb.append("\n=== ÓPTIMO ===\n");
            if (r.optimo != null)
                sb.append(String.format("x = %.4f\ny = %.4f\nZ = %.4f\n", r.optimo.x, r.optimo.y, r.valorOptimo));
            else
                sb.append("No hay punto óptimo.\n");

            areaSalida.setText(sb.toString());

        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error: " + ex.getMessage());
            ex.printStackTrace();
        }
    }

    // ---- clases auxiliares ----
    public static class Restric {
        public double a,b,c; public String signo;
        Restric(double a,double b,String signo,double c){ this.a=a;this.b=b;this.signo=signo;this.c=c; }
    }

    private static class DibujarPlano extends JPanel {
        private MetodoGrafico.Resultado res;
        private List<Restric> restrs;

        public DibujarPlano() {
            setPreferredSize(new Dimension(900,450));
            setBackground(Color.WHITE);
        }

        public void setResultado(MetodoGrafico.Resultado r, List<Restric> restrs) {
            this.res = r;
            this.restrs = restrs;
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth(), h = getHeight();
            g2.setColor(Color.LIGHT_GRAY);
            for (int i = 0; i < w; i += 50) g2.drawLine(i,0,i,h);
            for (int i = 0; i < h; i += 50) g2.drawLine(0,i,w,i);

            // Ejes
            g2.setColor(Color.BLACK);
            g2.setStroke(new BasicStroke(2));
            g2.drawLine(50, h-50, w-50, h-50); // x
            g2.drawLine(50, h-50, 50, 50); // y

            // Rótulos de ejes
            g2.setFont(new Font("Arial", Font.BOLD, 14));
            g2.drawString("x1", w-40, h-35);
            g2.drawString("x2", 30, 60);

            if (res == null || restrs == null) return;

            // Determinar escala según máximo
            double maxX = 1, maxY = 1;
            for (Point2D.Double p : res.vertices) {
                maxX = Math.max(maxX, p.x);
                maxY = Math.max(maxY, p.y);
            }
            for (Restric r : restrs) {
                if (Math.abs(r.a) > 1e-12) maxX = Math.max(maxX, r.c / r.a);
                if (Math.abs(r.b) > 1e-12) maxY = Math.max(maxY, r.c / r.b);
            }

            double scaleX = (w - 120) / maxX;
            double scaleY = (h - 120) / maxY;

            // Escalas numéricas en los ejes
            g2.setFont(new Font("Arial", Font.PLAIN, 12));
            for (int i = 0; i <= (int)Math.ceil(maxX); i++) {
                int xPix = toScreenX(i, scaleX, w);
                g2.drawLine(xPix, h-55, xPix, h-45);
                g2.drawString(Integer.toString(i), xPix-5, h-35);
            }
            for (int i = 0; i <= (int)Math.ceil(maxY); i++) {
                int yPix = toScreenY(i, scaleY, h);
                g2.drawLine(45, yPix, 55, yPix);
                g2.drawString(Integer.toString(i), 20, yPix+5);
            }

            // Dibujar restricciones
            int iColor = 0;
            Color[] pal = { new Color(135,206,235,180), new Color(152,251,152,180),
                            new Color(255,182,193,180), new Color(255,228,181,180) };
            for (Restric r : restrs) {
                g2.setColor(pal[iColor % pal.length]);
                iColor++;
                if (Math.abs(r.b) > 1e-8) {
                    double y1 = r.c / r.b;
                    double y2 = (r.c - r.a * maxX) / r.b;
                    int sx = toScreenX(0, scaleX, w);
                    int sy = toScreenY(y1, scaleY, h);
                    int ex = toScreenX(maxX, scaleX, w);
                    int ey = toScreenY(y2, scaleY, h);
                    g2.setStroke(new BasicStroke(2));
                    g2.drawLine(sx, sy, ex, ey);
                } else {
                    double xC = r.c / r.a;
                    int xpix = toScreenX(xC, scaleX, w);
                    g2.setStroke(new BasicStroke(2));
                    g2.drawLine(xpix, toScreenY(0, scaleY, h), xpix, toScreenY(maxY, scaleY, h));
                }
            }

            // Región factible
            if (res.vertices != null && !res.vertices.isEmpty()) {
                int n = res.vertices.size();
                int[] xs = new int[n];
                int[] ys = new int[n];
                for (int i = 0; i < n; i++) {
                    xs[i] = toScreenX(res.vertices.get(i).x, scaleX, w);
                    ys[i] = toScreenY(res.vertices.get(i).y, scaleY, h);
                }
                g2.setColor(new Color(200,200,255,80));
                g2.fillPolygon(xs, ys, n);
                g2.setColor(Color.BLUE);
                g2.setStroke(new BasicStroke(2));
                g2.drawPolygon(xs, ys, n);
            }

            // Vértices
            g2.setColor(Color.RED);
            for (Point2D.Double p : res.vertices) {
                int x = toScreenX(p.x, scaleX, w);
                int y = toScreenY(p.y, scaleY, h);
                g2.fillOval(x-4, y-4, 8,8);
            }

            // Óptimo
            if (res.optimo != null) {
                g2.setColor(Color.MAGENTA);
                int x = toScreenX(res.optimo.x, scaleX, w);
                int y = toScreenY(res.optimo.y, scaleY, h);
                g2.fillOval(x-6, y-6, 12, 12);
                g2.setColor(Color.BLACK);
                g2.drawString(String.format("Óptimo (%.3f, %.3f) Z=%.3f", res.optimo.x, res.optimo.y, res.valorOptimo),
                        x+8, y-8);
            }
        }

        private int toScreenX(double x, double scaleX, int w) {
            return 50 + (int) Math.round(x * scaleX);
        }
        private int toScreenY(double y, double scaleY, int h) {
            return h - 50 - (int) Math.round(y * scaleY);
        }
    }
}
