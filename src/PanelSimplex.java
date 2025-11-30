import javax.swing.*;
import javax.swing.table.*;
import java.awt.*;

public class PanelSimplex extends JPanel {

    private JTextField txtTipo, txtVars, txtRestr;
    private JTextArea areaCoefObj, areaRestr;
    private JTable tablaIter;
    private JComboBox<String> comboIter;
    private Simplex solver;
    private JPanel panelSensibilidad;

    public PanelSimplex() {

        setLayout(new BorderLayout(5,5));

        // ------------------ PANEL SUPERIOR ------------------
        JPanel panelSuperior = new JPanel(new BorderLayout(5,5));

        // --- Datos ---
        JPanel panelDatos = new JPanel(new GridLayout(3, 2, 5,5));
        txtTipo = new JTextField();
        txtVars = new JTextField();
        txtRestr = new JTextField();

        panelDatos.add(new JLabel("Tipo (max/min):"));
        panelDatos.add(txtTipo);

        panelDatos.add(new JLabel("Variables:"));
        panelDatos.add(txtVars);

        panelDatos.add(new JLabel("Restricciones:"));
        panelDatos.add(txtRestr);

        panelSuperior.add(panelDatos, BorderLayout.NORTH);

        // --- Función objetivo + restricciones ---
        JPanel centro = new JPanel(new GridLayout(1, 2, 5,5));
        centro.setPreferredSize(new Dimension(800, 150));

        JPanel p1 = new JPanel(new BorderLayout());
        p1.add(new JLabel("Coeficientes Objetivo:"), BorderLayout.NORTH);
        areaCoefObj = new JTextArea();
        areaCoefObj.setFont(new Font("Monospaced", Font.PLAIN, 14));
        p1.add(new JScrollPane(areaCoefObj), BorderLayout.CENTER);

        JPanel p2 = new JPanel(new BorderLayout());
        p2.add(new JLabel("Restricciones (a1 a2 ... signo b):"), BorderLayout.NORTH);
        areaRestr = new JTextArea();
        areaRestr.setFont(new Font("Monospaced", Font.PLAIN, 14));
        p2.add(new JScrollPane(areaRestr), BorderLayout.CENTER);

        centro.add(p1);
        centro.add(p2);

        panelSuperior.add(centro, BorderLayout.CENTER);

        // --- Botones ---
        JButton btnResolver = new JButton("Resolver Simplex");
        btnResolver.addActionListener(e -> ejecutarSimplex());

        JButton btnEjemplo = new JButton("Cargar Ejemplo");
        btnEjemplo.addActionListener(e -> cargarEjemplo());

        JPanel botones = new JPanel();
        botones.add(btnResolver);
        botones.add(btnEjemplo);

        comboIter = new JComboBox<>();
        comboIter.addActionListener(e -> mostrarIteracion());
        botones.add(new JLabel("Iteración:"));
        botones.add(comboIter);

        panelSuperior.add(botones, BorderLayout.SOUTH);

        add(panelSuperior, BorderLayout.NORTH);

        // ------------------ PANEL CENTRAL Y SENSIBILIDAD ------------------
        tablaIter = new JTable();
        tablaIter.setFont(new Font("Monospaced", Font.PLAIN, 14));

        panelSensibilidad = new JPanel();
        panelSensibilidad.setLayout(new BoxLayout(panelSensibilidad, BoxLayout.Y_AXIS));
        panelSensibilidad.setBorder(BorderFactory.createTitledBorder("Análisis de Sensibilidad"));

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT);
        split.setTopComponent(new JScrollPane(tablaIter));
        split.setBottomComponent(new JScrollPane(panelSensibilidad));
        split.setDividerLocation(250);
        split.setResizeWeight(0.5);

        add(split, BorderLayout.CENTER);
    }

    // ------------------ EJECUTAR SIMPLEX ------------------
    private void ejecutarSimplex() {
        panelSensibilidad.removeAll();
        comboIter.removeAllItems();

        try {
            String tipo = txtTipo.getText().trim().toLowerCase();
            if (!(tipo.equals("max") || tipo.equals("min"))) {
                JOptionPane.showMessageDialog(this, "Tipo inválido.");
                return;
            }

            int vars = Integer.parseInt(txtVars.getText().trim());
            int restr = Integer.parseInt(txtRestr.getText().trim());

            double[] cof = parseCoefObj(areaCoefObj.getText(), vars);

            String[] filas = areaRestr.getText().split("\\r?\\n");
            if (filas.length != restr) {
                JOptionPane.showMessageDialog(this, "Número de restricciones incorrecto.");
                return;
            }

            double[][] A = new double[restr][vars];
            String[] signos = new String[restr];
            double[] b = new double[restr];

            for (int i = 0; i < restr; i++) {
                RestricParsed rp = parseRestriccionLine(filas[i], vars);
                A[i] = rp.coefs;
                signos[i] = rp.signo;
                b[i] = rp.termino;
            }

            solver = new Simplex(tipo, vars, restr, cof, A, signos, b);
            solver.resolver();

            for (int i = 0; i < solver.getTablas().size(); i++) {
                comboIter.addItem("Iteración " + i);
            }

            mostrarIteracion();
            mostrarSensibilidad();

        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error: " + ex.getMessage());
            ex.printStackTrace();
        }
    }

    // ------------------ MOSTRAR ITERACIÓN ------------------
    private void mostrarIteracion() {
        if (solver == null || solver.getTablas().isEmpty()) return;

        int idx = comboIter.getSelectedIndex();
        if (idx < 0) return;

        double[][] matrix = solver.getTablas().get(idx).tabla;
        String[] headers = Utilidades.generarHeaders(matrix[0].length);

        DefaultTableModel model = new DefaultTableModel();
        for (String h : headers) model.addColumn(h);

        for (double[] fila : matrix) {
            Object[] row = new Object[fila.length];
            for (int j = 0; j < fila.length; j++) row[j] = String.format("%.4f", fila[j]);
            model.addRow(row);
        }

        tablaIter.setModel(model);
        tablaIter.setRowHeight(25);
        JTableHeader th = tablaIter.getTableHeader();
        th.setReorderingAllowed(false);
        th.setFont(new Font("Arial", Font.BOLD, 14));
        ((DefaultTableCellRenderer)th.getDefaultRenderer()).setHorizontalAlignment(SwingConstants.CENTER);
    }

    // ------------------ MOSTRAR SENSIBILIDAD ------------------
    private void mostrarSensibilidad() {
        if (solver == null) return;

        panelSensibilidad.removeAll();

        // --- Tabla coeficientes ---
        String[] encabezadosCoef = {"Variable", "Coef. Actual", "Valor Solución", "Estado"};
        DefaultTableModel modeloCoef = new DefaultTableModel(encabezadosCoef, 0);

        for (int i = 0; i < solver.getNumVariables(); i++) {
            String estado = solver.getSolucionOptima()[i] > 0 ? "BÁSICA" : "NO BÁSICA";
            modeloCoef.addRow(new Object[]{
                    "x" + (i+1),
                    String.format("%.4f", solver.getCoefObjetivo()[i]),
                    String.format("%.4f", solver.getSolucionOptima()[i]),
                    estado
            });
        }

        JTable tablaCoef = new JTable(modeloCoef) {
            @Override
            public Component prepareRenderer(TableCellRenderer renderer, int row, int column) {
                Component c = super.prepareRenderer(renderer, row, column);
                if (column == 3) { // columna Estado
                    String estado = (String)getValueAt(row, column);
                    c.setBackground(estado.equals("BÁSICA") ? new Color(198, 239, 206) : new Color(255, 199, 206));
                } else {
                    c.setBackground(Color.WHITE);
                }
                return c;
            }
        };

        tablaCoef.setRowHeight(25);
        tablaCoef.getTableHeader().setReorderingAllowed(false);
        tablaCoef.getTableHeader().setFont(new Font("Arial", Font.BOLD, 14));
        ((DefaultTableCellRenderer)tablaCoef.getTableHeader().getDefaultRenderer()).setHorizontalAlignment(SwingConstants.CENTER);

        JScrollPane scrollCoef = new JScrollPane(tablaCoef);
        scrollCoef.setPreferredSize(new Dimension(800, 150));
        scrollCoef.setBorder(BorderFactory.createTitledBorder("ANÁLISIS DE COEFICIENTES - FUNCIÓN OBJETIVO"));

        // --- Tabla restricciones ---
        String[] encabezadosTerm = {"Restricción", "Término Indep.", "Signo", "Holgura", "Precio Sombra"};
        DefaultTableModel modeloTerm = new DefaultTableModel(encabezadosTerm, 0);

        double[] holguras = solver.getHolguras();
        double[] preciosSombra = solver.getPreciosSombra();
        String[] signos = solver.getSignosRestricciones();
        double[] terminos = solver.getTerminosIndependientes();

        for (int i = 0; i < solver.getNumRestricciones(); i++) {
            modeloTerm.addRow(new Object[]{
                    "R" + (i+1),
                    String.format("%.4f", terminos[i]),
                    signos[i],
                    String.format("%.4f", holguras[i]),
                    String.format("%.4f", preciosSombra[i])
            });
        }

        JTable tablaTerm = new JTable(modeloTerm);
        tablaTerm.setRowHeight(25);
        tablaTerm.getTableHeader().setReorderingAllowed(false);
        tablaTerm.getTableHeader().setFont(new Font("Arial", Font.BOLD, 14));
        ((DefaultTableCellRenderer)tablaTerm.getTableHeader().getDefaultRenderer()).setHorizontalAlignment(SwingConstants.CENTER);

        JScrollPane scrollTerm = new JScrollPane(tablaTerm);
        scrollTerm.setPreferredSize(new Dimension(800, 150));
        scrollTerm.setBorder(BorderFactory.createTitledBorder("ANÁLISIS DE RESTRICCIONES"));

        // --- Agregar tablas al panel ---
        panelSensibilidad.add(scrollCoef);
        panelSensibilidad.add(Box.createRigidArea(new Dimension(0,10)));
        panelSensibilidad.add(scrollTerm);

        panelSensibilidad.revalidate();
        panelSensibilidad.repaint();
    }

    // ------------------ UTILIDADES ------------------
    private double[] parseCoefObj(String txt, int vars) {
        String[] p = txt.trim().split("[,\\s]+");
        if (p.length != vars) throw new RuntimeException("Coeficientes incorrectos.");
        double[] v = new double[vars];
        for (int i = 0; i < vars; i++) v[i] = Double.parseDouble(p[i]);
        return v;
    }

    private static class RestricParsed {
        double[] coefs;
        String signo;
        double termino;
        RestricParsed(double[] c, String s, double t) { coefs = c; signo = s; termino = t; }
    }

    private RestricParsed parseRestriccionLine(String linea, int vars) {
        String[] t = linea.split("[,\\s]+");
        if (t.length < vars + 2) throw new RuntimeException("Formato inválido.");

        double[] c = new double[vars];
        for (int i = 0; i < vars; i++) c[i] = Double.parseDouble(t[i]);

        String s = t[vars];
        double val = Double.parseDouble(t[vars + 1]);

        return new RestricParsed(c, s, val);
    }

    private void cargarEjemplo() {
        txtTipo.setText("max");
        txtVars.setText("2");
        txtRestr.setText("3");
        areaCoefObj.setText("3 2");
        areaRestr.setText("1 0 <= 4\n0 2 <= 12\n3 2 <= 18");
    }
}
