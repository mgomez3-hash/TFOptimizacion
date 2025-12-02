import javax.swing.*;
import java.awt.*;

public class VentanaPrincipal extends JFrame {

    public VentanaPrincipal() {
        setTitle("OptimiTF - Solver Programación Lineal (Simplex y Gráfico)");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1000, 700);
        setLocationRelativeTo(null);

        JTabbedPane tabs = new JTabbedPane();

        tabs.addTab("Método Simplex", new PanelSimplex());
        tabs.add("Gran M", new PanelGranM());
        tabs.addTab("Método Gráfico (2 variables)", new PanelGrafico());

        add(tabs, BorderLayout.CENTER);

        setVisible(true);
    }
}
