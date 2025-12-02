import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.List;

public class PanelGranM extends JPanel {

    private JTextField txtVars, txtRestr;
    private JTable tablaRestricciones;
    private JTable tablaObjetivo;
    private JComboBox<String> comboTipo;
    private JButton btnGenerar, btnResolver;
    private JPanel panelIteraciones;

    public PanelGranM() {

        setLayout(new BorderLayout());

        // -----------------------------------------------------------
        //             PANEL SUPERIOR (datos iniciales)
        // -----------------------------------------------------------
        JPanel panelArriba = new JPanel(new GridLayout(2, 4, 10, 10));
        panelArriba.setBorder(BorderFactory.createTitledBorder("Datos del Modelo"));

        panelArriba.add(new JLabel("Variables:"));
        txtVars = new JTextField();
        panelArriba.add(txtVars);

        panelArriba.add(new JLabel("Restricciones:"));
        txtRestr = new JTextField();
        panelArriba.add(txtRestr);

        panelArriba.add(new JLabel("Tipo:"));
        comboTipo = new JComboBox<>(new String[]{"max", "min"});
        panelArriba.add(comboTipo);

        btnGenerar = new JButton("Generar Tablas");
        panelArriba.add(btnGenerar);

        btnResolver = new JButton("Resolver Gran M");
        btnResolver.setEnabled(false);
        panelArriba.add(btnResolver);

        add(panelArriba, BorderLayout.NORTH);

        // -----------------------------------------------------------
        //                 PANEL CENTRAL
        // -----------------------------------------------------------
        JPanel panelCentro = new JPanel(new GridLayout(2, 1));
        panelCentro.setBorder(BorderFactory.createTitledBorder("Ingreso de datos"));

        // -------- tabla de restricciones --------
        tablaRestricciones = new JTable();
        JScrollPane scrollR = new JScrollPane(tablaRestricciones);
        scrollR.setBorder(BorderFactory.createTitledBorder("Restricciones"));

        // -------- tabla función objetivo --------
        tablaObjetivo = new JTable();
        JScrollPane scrollF = new JScrollPane(tablaObjetivo);
        scrollF.setBorder(BorderFactory.createTitledBorder("Función Objetivo"));

        panelCentro.add(scrollR);
        panelCentro.add(scrollF);
        add(panelCentro, BorderLayout.CENTER);

        // -----------------------------------------------------------
        //             PANEL INFERIOR (iteraciones)
        // -----------------------------------------------------------
        panelIteraciones = new JPanel();
        panelIteraciones.setLayout(new BoxLayout(panelIteraciones, BoxLayout.Y_AXIS));
        JScrollPane scrollIter = new JScrollPane(panelIteraciones);
        scrollIter.setBorder(BorderFactory.createTitledBorder("Iteraciones del Método"));
        add(scrollIter, BorderLayout.SOUTH);

        // ===========================================================
        //   ACCIÓN BOTÓN: GENERAR TABLAS PARA LLENAR RESTRICCIONES
        // ===========================================================
        btnGenerar.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                generarTablas();
            }
        });

        // ===========================================================
        //   ACCIÓN BOTÓN: RESOLVER GRAN M
        // ===========================================================
        btnResolver.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                resolverGranM();
            }
        });
    }

    // -----------------------------------------------------------
    //       GENERAR TABLAS PARA LLENAR RESTRICCIONES Y FO
    // -----------------------------------------------------------
    private void generarTablas() {
        int nVars = Integer.parseInt(txtVars.getText());
        int nRestr = Integer.parseInt(txtRestr.getText());

        // tabla de restricciones
        String[] encabezado = new String[nVars + 2];
        for (int i = 0; i < nVars; i++)
            encabezado[i] = "x" + (i + 1);

        encabezado[nVars] = "Signo";
        encabezado[nVars + 1] = "b";

        DefaultTableModel modeloR = new DefaultTableModel(encabezado, nRestr);
        tablaRestricciones.setModel(modeloR);

        // columna de signos
        JComboBox<String> combo = new JComboBox<>(new String[]{"<=", ">=", "="});
        tablaRestricciones.getColumnModel().getColumn(nVars).setCellEditor(new DefaultCellEditor(combo));

        // tabla función objetivo
        String[] encFO = new String[nVars];
        for (int i = 0; i < nVars; i++)
            encFO[i] = "x" + (i + 1);

        tablaObjetivo.setModel(new DefaultTableModel(encFO, 1));

        btnResolver.setEnabled(true);
        panelIteraciones.removeAll();
        panelIteraciones.revalidate();
        panelIteraciones.repaint();
    }

    // -----------------------------------------------------------
    //                RESOLVER POR GRAN M
    // -----------------------------------------------------------
    private void resolverGranM() {

        int nVars = Integer.parseInt(txtVars.getText());
        int nRestr = Integer.parseInt(txtRestr.getText());

        double[][] A = new double[nRestr][nVars];
        double[] b = new double[nRestr];
        String[] signos = new String[nRestr];
        double[] c = new double[nVars];

        // ========= obtener restricciones ==========
        for (int i = 0; i < nRestr; i++) {
            for (int j = 0; j < nVars; j++) {
                A[i][j] = Double.parseDouble(tablaRestricciones.getValueAt(i, j).toString());
            }

            signos[i] = tablaRestricciones.getValueAt(i, nVars).toString();
            b[i] = Double.parseDouble(tablaRestricciones.getValueAt(i, nVars + 1).toString());
        }

        // ========= obtener función objetivo ==========
        for (int j = 0; j < nVars; j++) {
            c[j] = Double.parseDouble(tablaObjetivo.getValueAt(0, j).toString());
        }

        boolean esMax = comboTipo.getSelectedItem().toString().equals("max");

        // ========= ejecutar Método Gran M ==========
        GranM gm = new GranM(A, signos, b, c, esMax);
        gm.resolver();

        List<double[][]> iteraciones = gm.getIteraciones();

        // ========= mostrar iteraciones ==========
        panelIteraciones.removeAll();

        int iter = 1;
        for (double[][] tabla : iteraciones) {
            panelIteraciones.add(new JLabel("Iteración " + iter));
            panelIteraciones.add(crearTabla(tabla));
            iter++;
        }

        panelIteraciones.revalidate();
        panelIteraciones.repaint();
    }

    // -----------------------------------------------------------
    //     CREAR TABLA JTABLE A PARTIR DE MATRIZ DOUBLE
    // -----------------------------------------------------------
    private JScrollPane crearTabla(double[][] matriz) {
        int filas = matriz.length;
        int cols = matriz[0].length;

        String[] header = new String[cols];
        for (int i = 0; i < cols; i++) header[i] = "C" + (i + 1);

        DefaultTableModel modelo = new DefaultTableModel(header, filas);

        for (int i = 0; i < filas; i++) {
            for (int j = 0; j < cols; j++) {
                modelo.setValueAt(matriz[i][j], i, j);
            }
        }

        JTable t = new JTable(modelo);
        return new JScrollPane(t);
    }
}
