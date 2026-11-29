import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.File;
import java.util.List;

public class VentanaLaberinto extends JFrame implements ActionListener {

    private JLabel titulo = new JLabel("Laberinto", JLabel.CENTER);

    private JButton btnDFS = new JButton("DFS");
    private JButton btnBFS = new JButton("BFS");
    private JButton btnDijkstra = new JButton("Dijkstra");
    private JButton btnTodos = new JButton("Todos");
    private JButton btnCargar = new JButton("Cargar Archivo");
    private JButton btnSalir = new JButton("Salir");


    private JCheckBox chkAnimar = new JCheckBox("Animar paso a paso", true);
    private JTextField txtPausa = new JTextField("200", 5);
    private JButton btnSaltar = new JButton("Saltar al final");

    private JTextArea area = new JTextArea();

    private JLabel leyenda = new JLabel(
            "Leyenda:  + - | = paredes   (espacio) = libre   E = entrada   "
                    + "S = salida   . = visitado   @ = vertice actual   * = camino final",
            JLabel.CENTER);

    private JFileChooser selector;

    private LectorLaberinto lector = null;
    private Grafo grafo = null;


    private char[][] mapa;
    private int[][] ids;

    private Timer timer = new Timer(200, this);
    private List<Vertice> ordenAnimacion;
    private ResultadoBusqueda resultadoAnimacion;
    private boolean[] visitadoAnimacion;
    private int pasoActual = 0;
    private boolean animando = false;

    public VentanaLaberinto() {

        setTitle("Laberinto");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(900, 700);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());


        File carpeta = new File("ejemplos").getAbsoluteFile();

        if (!carpeta.isDirectory()) {
            carpeta = new File(".").getAbsoluteFile();
        }

        selector = new JFileChooser(carpeta);

        titulo.setFont(new Font("Serif", Font.PLAIN, 30));

        JPanel botones = new JPanel(new FlowLayout());

        botones.add(btnDFS);
        botones.add(btnBFS);
        botones.add(btnDijkstra);
        botones.add(btnTodos);
        botones.add(btnCargar);
        botones.add(btnSalir);

        JPanel opciones = new JPanel(new FlowLayout());

        opciones.add(chkAnimar);
        opciones.add(new JLabel("Pausa (ms):"));
        opciones.add(txtPausa);
        opciones.add(btnSaltar);

        btnDFS.addActionListener(this);
        btnBFS.addActionListener(this);
        btnDijkstra.addActionListener(this);
        btnTodos.addActionListener(this);
        btnCargar.addActionListener(this);
        btnSalir.addActionListener(this);
        btnSaltar.addActionListener(this);

        JPanel controles = new JPanel(new GridLayout(2, 1));
        controles.add(botones);
        controles.add(opciones);

        JPanel norte = new JPanel(new BorderLayout());
        norte.add(titulo, BorderLayout.NORTH);
        norte.add(controles, BorderLayout.CENTER);


        area.setFont(new Font("Monospaced", Font.PLAIN, 14));
        area.setEditable(false);
        area.setText("Presiona \"Cargar Archivo\" para elegir un laberinto.");

        add(norte, BorderLayout.NORTH);
        add(new JScrollPane(area), BorderLayout.CENTER);
        add(leyenda, BorderLayout.SOUTH);
    }



    public void actionPerformed(ActionEvent e) {

        Object origen = e.getSource();


        if (origen == timer) {
            siguientePaso();
            return;
        }


        boolean estabaAnimando = animando;

        timer.stop();

        animando = false;

        if (origen == btnCargar) {

            cargarArchivo();

        } else if (origen == btnSalir) {

            System.exit(0);

        } else if (origen == btnSaltar) {

            if (estabaAnimando) {
                mostrarFinal();
            }

        } else if (grafo == null) {

            JOptionPane.showMessageDialog(this,
                    "Primero debes cargar un laberinto (Cargar Archivo).");

        } else if (origen == btnDFS) {

            List<Vertice> orden = grafo.DFS();

            despliegaLaberinto(orden, grafo.getResultadoDFS());

        } else if (origen == btnBFS) {

            List<Vertice> orden = grafo.BFS();

            despliegaLaberinto(orden, grafo.getResultadoBFS());

        } else if (origen == btnDijkstra) {

            List<Vertice> orden = grafo.caminoMasCorto();

            despliegaLaberinto(orden, grafo.getResultadoDijkstra());

        } else if (origen == btnTodos) {

            mostrarTodos();
        }
    }



    private void cargarArchivo() {

        int respuesta = selector.showOpenDialog(this);

        if (respuesta != JFileChooser.APPROVE_OPTION) {
            return;
        }

        File archivo = selector.getSelectedFile();


        LectorLaberinto nuevoLector = new LectorLaberinto();

        String error = nuevoLector.cargarLaberinto(archivo.getPath());

        if (error != null) {

            String mensaje = "No se pudo cargar el laberinto:\n" + error;

            if (grafo != null) {
                mensaje = mensaje + "\n\nSe conserva el laberinto anterior.";
            }

            JOptionPane.showMessageDialog(this, mensaje, "Error",
                    JOptionPane.ERROR_MESSAGE);

            return;
        }

        lector = nuevoLector;


        grafo = lector.construirGrafo();

        mapa = lector.getLaberinto();

        ids = new int[lector.getFilas()][lector.getColumnas()];

        for (int id = 1; id <= grafo.getMaxId(); id++) {

            Vertice v = grafo.obtenerVertice(id);

            if (v != null) {
                ids[v.getFila()][v.getColumna()] = id;
            }
        }

        boolean[] nadie = new boolean[grafo.getMaxId() + 1];

        area.setText(dibujar(nadie, nadie, -1)
                + "\nLaberinto cargado: " + lector.getFilas() + " filas x "
                + lector.getColumnas() + " columnas, "
                + grafo.cantidadVertices() + " vertices.");

        area.setCaretPosition(0);
    }


    public void despliegaLaberinto(List<Vertice> ordenVisita,
                                   ResultadoBusqueda resultado) {

        ordenAnimacion = ordenVisita;
        resultadoAnimacion = resultado;

        if (chkAnimar.isSelected()) {

            visitadoAnimacion = new boolean[grafo.getMaxId() + 1];
            pasoActual = 0;
            animando = true;

            timer.setDelay(leerPausa());
            timer.start();

        } else {

            mostrarFinal();
        }
    }


    private void siguientePaso() {


        if (pasoActual >= ordenAnimacion.size()) {

            timer.stop();
            animando = false;
            mostrarFinal();

            return;
        }

        Vertice actual = ordenAnimacion.get(pasoActual);

        visitadoAnimacion[actual.getId()] = true;

        pasoActual++;

        boolean[] nadie = new boolean[grafo.getMaxId() + 1];

        area.setText(dibujar(visitadoAnimacion, nadie, actual.getId())
                + "\n" + resultadoAnimacion.getNombreAlgoritmo()
                + ": paso " + pasoActual + " de " + ordenAnimacion.size()
                + "  -  Actual: " + actual);

        area.setCaretPosition(0);
    }


    private void mostrarFinal() {

        boolean[] visitado = new boolean[grafo.getMaxId() + 1];

        for (int i = 0; i < ordenAnimacion.size(); i++) {
            visitado[ordenAnimacion.get(i).getId()] = true;
        }

        boolean[] camino = marcarCamino(resultadoAnimacion);

        area.setText(dibujar(visitado, camino, -1) + "\n"
                + resumen(resultadoAnimacion));

        area.setCaretPosition(0);
    }


    private void mostrarTodos() {

        if (grafo.getResultadoDFS() == null) {
            grafo.DFS();
        }

        if (grafo.getResultadoBFS() == null) {
            grafo.BFS();
        }

        if (grafo.getResultadoDijkstra() == null) {
            grafo.caminoMasCorto();
        }

        ResultadoBusqueda[] resultados = {
                grafo.getResultadoDFS(),
                grafo.getResultadoBFS(),
                grafo.getResultadoDijkstra()
        };

        boolean[] nadie = new boolean[grafo.getMaxId() + 1];

        String texto = "";

        for (int i = 0; i < resultados.length; i++) {

            ResultadoBusqueda r = resultados[i];

            texto = texto + "===== " + r.getNombreAlgoritmo() + " =====\n";

            if (r.isSolucionEncontrada()) {
                texto = texto + dibujar(nadie, marcarCamino(r), -1);
            }

            texto = texto + resumen(r) + "\n\n";
        }

        area.setText(texto);

        area.setCaretPosition(0);
    }


    private int leerPausa() {

        String texto = txtPausa.getText().trim();

        boolean valida = texto.length() > 0 && texto.length() <= 4;

        for (int i = 0; i < texto.length(); i++) {

            char c = texto.charAt(i);

            if (c < '0' || c > '9') {
                valida = false;
            }
        }

        int pausa = 200;

        if (valida) {
            pausa = Integer.parseInt(texto);
        } else {
            txtPausa.setText("200");
        }

        if (pausa < 1) {
            pausa = 1;
        }

        return pausa;
    }


    private String resumen(ResultadoBusqueda r) {

        String texto = r.getNombreAlgoritmo() + ": "
                + r.getCantidadVisitados() + " visitados";

        if (r.isSolucionEncontrada()) {
            texto = texto + ", " + r.getLongitudMovimientos() + " movimientos";
        } else {
            texto = texto + ". No existe camino entre la entrada y la salida";
        }

        texto = texto + "  (tiempo: " + r.getTiempoNanosegundos() + " ns)";

        return texto;
    }

    private boolean[] marcarCamino(ResultadoBusqueda r) {

        boolean[] camino = new boolean[grafo.getMaxId() + 1];

        List<Vertice> lista = r.getCamino();

        for (int i = 0; i < lista.size(); i++) {
            camino[lista.get(i).getId()] = true;
        }

        return camino;
    }


    private String dibujar(boolean[] visitado, boolean[] camino, int actualId) {

        String texto = "";

        for (int f = 0; f < mapa.length; f++) {

            String linea = "";

            for (int c = 0; c < mapa[f].length; c++) {

                char simbolo = mapa[f][c];

                int id = ids[f][c];

                if (id != 0) {

                    simbolo = ' ';

                    if (id == actualId) {
                        simbolo = '@';
                    } else if (id == grafo.getIdEntrada()) {
                        simbolo = 'E';
                    } else if (id == grafo.getIdSalida()) {
                        simbolo = 'S';
                    } else if (camino[id]) {
                        simbolo = '*';
                    } else if (visitado[id]) {
                        simbolo = '.';
                    }
                }

                linea = linea + simbolo;
            }

            texto = texto + linea + "\n";
        }

        return texto;
    }
}
