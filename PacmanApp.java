import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.*;
import java.util.List;

/**
 * Clase principal de la aplicación Pac-Man Inteligente.
 * Gestiona la interfaz gráfica (Swing), las estructuras de datos del tablero
 * y el bucle de juego en tiempo real.
 */
public class PacmanApp extends JFrame {

    // =========================================================================
    // DATOS DE ENTRADA: Mapas predefinidos para demostrar distintos escenarios
    // '#' = Muro, '.' = Punto, 'P' = Pac-Man, 'F' = Fantasma
    // =========================================================================
    private static final Map<String, String[]> MAPAS = new LinkedHashMap<>();
    static {
        MAPAS.put("1. Laberinto Clásico (Equilibrado)", new String[]{
                "####################",
                "#P.......##.......F#",
                "#.####.#.##.#.####.#",
                "#......#....#......#",
                "#.####.######.####.#",
                "#..................#",
                "#.####.#.##.#.####.#",
                "#......#.##.#......#",
                "######.#.##.#.######",
                "#........##........#",
                "####################"
        });
        MAPAS.put("2. Espacio Abierto (Prueba Eficiencia)", new String[]{
                "####################",
                "#P.................#",
                "#..................#",
                "#........##........#",
                "#........##........#",
                "#........##........#",
                "#..................#",
                "#..................#",
                "#.................F#",
                "#..................#",
                "####################"
        });
        MAPAS.put("3. Callejón sin Salida (Prueba Trampa)", new String[]{
                "####################",
                "#P...#.............#",
                "#.##.#.###########.#",
                "#..#.#.#.........#.#",
                "##.#.#.#.#######.#.#",
                "#..#...#.#.....#.#.#",
                "#.######.#.###.#.#.#",
                "#........#...#...#F#",
                "####################"
        });
    }

    private static final int TAM_CELDA = 34;

    // Estructuras de datos del entorno
    private char[][] matrizMapa;                        // Matriz 2D para renderizado y límites
    private Map<Point, List<Point>> grafo;              // Grafo mediante diccionario de adyacencia
    private Set<Point> puntosRestantes;                 // Conjunto Hash para acceso O(1) a los puntos
    private Point pacmanPos;                            // Coordenada (fila, col) de Pac-Man
    private Point fantasmaPos;                          // Coordenada (fila, col) del Fantasma

    // Estado del juego y visualización algorítmica
    private String mapaActualNombre;
    private boolean usarAEstrella = true;               // true = A* (RA3), false = BFS (RA2)
    private boolean mostrarExploracion = true;
    private boolean pausado = true;
    private boolean juegoTerminado = false;
    private int puntuacion = 0;
    private ResultadoBusqueda ultimoResultado;

    // Componentes de la interfaz Swing
    private TableroPanel panelTablero;
    private JLabel lblEstado;
    private JLabel lblMetricas;
    private JButton btnPlay;
    private javax.swing.Timer timerJuego;

    public PacmanApp() {
        setTitle("Pac-Man IA - Proyecto Programación Avanzada (RA2 y RA3)");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setResizable(false);
        setLayout(new BorderLayout());

        mapaActualNombre = MAPAS.keySet().iterator().next();
        grafo = new HashMap<>();
        puntosRestantes = new HashSet<>();

        construirInterfaz();
        cargarMapa(mapaActualNombre);

        // Temporizador que mueve al fantasma cada 450 milisegundos
        timerJuego = new javax.swing.Timer(450, e -> bucleJuego());
        timerJuego.start();

        pack();
        setLocationRelativeTo(null); // Centrar ventana en pantalla
    }

    // -------------------------------------------------------------------------
    // 1. CONSTRUCCIÓN DE LA INTERFAZ GRÁFICA (Swing)
    // -------------------------------------------------------------------------
    private void construirInterfaz() {
        // Panel superior de controles
        JPanel panelControl = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 8));
        panelControl.setBackground(new Color(30, 30, 46));

        JLabel lblMapa = new JLabel("Mapa:");
        lblMapa.setForeground(Color.WHITE);
        panelControl.add(lblMapa);

        JComboBox<String> comboMapas = new JComboBox<>(MAPAS.keySet().toArray(new String[0]));
        comboMapas.setFocusable(false); // Evita que robe el foco del teclado
        comboMapas.addActionListener(e -> cargarMapa((String) comboMapas.getSelectedItem()));
        panelControl.add(comboMapas);

        // Selectores de algoritmo (RA2 vs RA3)
        JRadioButton rbBFS = new JRadioButton("Exacto (BFS)");
        rbBFS.setBackground(new Color(30, 30, 46));
        rbBFS.setForeground(new Color(255, 121, 198));
        rbBFS.setFocusable(false);

        JRadioButton rbAStar = new JRadioButton("Heurístico (A*)", true);
        rbAStar.setBackground(new Color(30, 30, 46));
        rbAStar.setForeground(new Color(80, 250, 123));
        rbAStar.setFocusable(false);

        ButtonGroup grupoIA = new ButtonGroup();
        grupoIA.add(rbBFS);
        grupoIA.add(rbAStar);

        rbBFS.addActionListener(e -> { usarAEstrella = false; recalcularRuta(); });
        rbAStar.addActionListener(e -> { usarAEstrella = true; recalcularRuta(); });

        panelControl.add(rbBFS);
        panelControl.add(rbAStar);

        // Checkbox para mostrar el área explorada por el algoritmo
        JCheckBox chkVerNodos = new JCheckBox("Ver exploración", true);
        chkVerNodos.setBackground(new Color(30, 30, 46));
        chkVerNodos.setForeground(Color.WHITE);
        chkVerNodos.setFocusable(false);
        chkVerNodos.addActionListener(e -> {
            mostrarExploracion = chkVerNodos.isSelected();
            panelTablero.repaint();
        });
        panelControl.add(chkVerNodos);

        // Botones de acción
        btnPlay = new JButton("▶ Iniciar");
        btnPlay.setBackground(new Color(139, 233, 253));
        btnPlay.setFocusable(false);
        btnPlay.addActionListener(e -> alternarPausa());
        panelControl.add(btnPlay);

        JButton btnReset = new JButton("↻ Reiniciar");
        btnReset.setBackground(new Color(255, 184, 108));
        btnReset.setFocusable(false);
        btnReset.addActionListener(e -> cargarMapa(mapaActualNombre));
        panelControl.add(btnReset);

        JButton btnComparar = new JButton("📊 Comparar");
        btnComparar.setBackground(new Color(189, 147, 249));
        btnComparar.setFocusable(false);
        btnComparar.addActionListener(e -> mostrarComparativa());
        panelControl.add(btnComparar);

        add(panelControl, BorderLayout.NORTH);

        // Panel central donde se dibuja el tablero
        panelTablero = new TableroPanel();
        add(panelTablero, BorderLayout.CENTER);

        // Panel inferior de métricas en tiempo real
        JPanel panelInfo = new JPanel(new GridLayout(2, 1, 2, 2));
        panelInfo.setBackground(new Color(30, 30, 46));
        panelInfo.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));

        lblEstado = new JLabel("Usa las FLECHAS para mover a Pac-Man. Pulsa 'Iniciar' para activar al fantasma.");
        lblEstado.setForeground(new Color(241, 250, 140));
        lblEstado.setFont(new Font("Monospaced", Font.BOLD, 12));

        lblMetricas = new JLabel("Métricas IA -> Esperando cálculo...");
        lblMetricas.setForeground(new Color(139, 233, 253));
        lblMetricas.setFont(new Font("Monospaced", Font.PLAIN, 12));

        panelInfo.add(lblEstado);
        panelInfo.add(lblMetricas);
        add(panelInfo, BorderLayout.SOUTH);

        // Control de teclado para mover a Pac-Man
        addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                switch (e.getKeyCode()) {
                    case KeyEvent.VK_UP    -> moverPacman(-1, 0);
                    case KeyEvent.VK_DOWN  -> moverPacman(1, 0);
                    case KeyEvent.VK_LEFT  -> moverPacman(0, -1);
                    case KeyEvent.VK_RIGHT -> moverPacman(0, 1);
                }
            }
        });
        setFocusable(true);
    }

    // -------------------------------------------------------------------------
    // 2. CARGA DEL MAPA Y CONSTRUCCIÓN DEL GRAFO DE ADYACENCIA
    // -------------------------------------------------------------------------
    private void cargarMapa(String nombre) {
        this.mapaActualNombre = nombre;
        String[] filasTexto = MAPAS.get(nombre);
        int filas = filasTexto.length;
        int cols = filasTexto[0].length();

        matrizMapa = new char[filas][cols];
        grafo.clear();
        puntosRestantes.clear();
        puntuacion = 0;
        pausado = true;
        juegoTerminado = false;
        btnPlay.setText("▶ Iniciar");

        // Rellenar matriz e identificar posiciones iniciales
        for (int f = 0; f < filas; f++) {
            for (int c = 0; c < cols; c++) {
                char celda = filasTexto[f].charAt(c);
                matrizMapa[f][c] = celda;

                if (celda == 'P') {
                    pacmanPos = new Point(f, c);
                } else if (celda == 'F') {
                    fantasmaPos = new Point(f, c);
                } else if (celda == '.') {
                    puntosRestantes.add(new Point(f, c));
                }
            }
        }

        // Construir el Grafo no dirigido solo con las casillas transitables
        int[][] direcciones = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}}; // Arriba, Abajo, Izq, Der
        for (int f = 0; f < filas; f++) {
            for (int c = 0; c < cols; c++) {
                if (matrizMapa[f][c] != '#') {
                    Point actual = new Point(f, c);
                    List<Point> vecinos = new ArrayList<>();
                    for (int[] dir : direcciones) {
                        int nf = f + dir[0];
                        int nc = c + dir[1];
                        if (nf >= 0 && nf < filas && nc >= 0 && nc < cols && matrizMapa[nf][nc] != '#') {
                            vecinos.add(new Point(nf, nc));
                        }
                    }
                    grafo.put(actual, vecinos);
                }
            }
        }

        panelTablero.setPreferredSize(new Dimension(cols * TAM_CELDA, filas * TAM_CELDA));
        pack();
        recalcularRuta();
        requestFocusInWindow();
    }

    // -------------------------------------------------------------------------
    // 3. LÓGICA DE JUEGO, RECÁLCULO Y COMPARATIVA
    // -------------------------------------------------------------------------
    private void recalcularRuta() {
        if (usarAEstrella) {
            ultimoResultado = BuscadorIA.buscarCaminoAEstrella(grafo, fantasmaPos, pacmanPos);
        } else {
            ultimoResultado = BuscadorIA.buscarCaminoBFS(grafo, fantasmaPos, pacmanPos);
        }

        String nombreAlg = usarAEstrella ? "Heurístico (A*)" : "Exacto (BFS)";
        int pasos = Math.max(0, ultimoResultado.camino.size() - 1);

        lblMetricas.setText(String.format(
                "IA: %s | Nodos explorados: %d | Tiempo: %.4f ms | Distancia ruta: %d pasos",
                nombreAlg, ultimoResultado.totalExplorados, ultimoResultado.tiempoMs, pasos
        ));
        panelTablero.repaint();
    }

    private void moverPacman(int df, int dc) {
        if (juegoTerminado) return;

        Point nuevaPos = new Point(pacmanPos.x + df, pacmanPos.y + dc);
        // Validamos en O(1) si la casilla destino pertenece al grafo transitable
        if (grafo.containsKey(nuevaPos)) {
            pacmanPos = nuevaPos;
            // Si había un punto, lo eliminamos en O(1) del HashSet
            if (puntosRestantes.remove(nuevaPos)) {
                puntuacion += 10;
            }
            recalcularRuta();
            comprobarFinJuego();
        }
    }

    private void bucleJuego() {
        if (!pausado && !juegoTerminado) {
            recalcularRuta();
            // El índice 0 es la posición actual del fantasma; el índice 1 es el siguiente paso óptimo
            if (ultimoResultado.camino.size() > 1) {
                fantasmaPos = ultimoResultado.camino.get(1);
                recalcularRuta();
                comprobarFinJuego();
            }
        }
    }

    private void comprobarFinJuego() {
        if (fantasmaPos.equals(pacmanPos)) {
            juegoTerminado = true;
            pausado = true;
            lblEstado.setText("¡GAME OVER! El fantasma ha atrapado a Pac-Man.");
            lblEstado.setForeground(new Color(255, 85, 85));
        } else if (puntosRestantes.isEmpty()) {
            juegoTerminado = true;
            pausado = true;
            lblEstado.setText("¡VICTORIA! Todos los puntos recogidos. Puntuación: " + puntuacion);
            lblEstado.setForeground(new Color(80, 250, 123));
        } else {
            lblEstado.setText("Puntuación: " + puntuacion + " | Puntos restantes: " + puntosRestantes.size());
            lblEstado.setForeground(new Color(241, 250, 140));
        }
        panelTablero.repaint();
    }

    private void alternarPausa() {
        if (!juegoTerminado) {
            pausado = !pausado;
            btnPlay.setText(pausado ? "▶ Reanudar" : "⏸ Pausar");
            requestFocusInWindow();
        }
    }

    private void mostrarComparativa() {
        ResultadoBusqueda resBFS = BuscadorIA.buscarCaminoBFS(grafo, fantasmaPos, pacmanPos);
        ResultadoBusqueda resAStar = BuscadorIA.buscarCaminoAEstrella(grafo, fantasmaPos, pacmanPos);

        double mejora = resBFS.totalExplorados > 0
                ? ((double) (resBFS.totalExplorados - resAStar.totalExplorados) / resBFS.totalExplorados) * 100.0
                : 0.0;

        String mensaje = String.format(
                "COMPARATIVA EN TIEMPO REAL (%s)\n" +
                        "Fantasma: [%d, %d]  --->  Pac-Man: [%d, %d]\n" +
                        "----------------------------------------------------------\n" +
                        "1. ALGORITMO EXACTO (BFS - Búsqueda en Anchura):\n" +
                        "   • Nodos explorados: %d casillas\n" +
                        "   • Tiempo ejecución: %.4f ms\n" +
                        "   • Longitud camino:  %d pasos (Óptimo)\n\n" +
                        "2. PROGRAMACIÓN HEURÍSTICA (A* con Distancia Manhattan):\n" +
                        "   • Nodos explorados: %d casillas\n" +
                        "   • Tiempo ejecución: %.4f ms\n" +
                        "   • Longitud camino:  %d pasos (Óptimo)\n" +
                        "----------------------------------------------------------\n" +
                        "CONCLUSIÓN:\n" +
                        "La heurística A* reduce los nodos explorados en un %.1f%%\n" +
                        "garantizando exactamente la misma ruta óptima.",
                mapaActualNombre, fantasmaPos.x, fantasmaPos.y, pacmanPos.x, pacmanPos.y,
                resBFS.totalExplorados, resBFS.tiempoMs, Math.max(0, resBFS.camino.size() - 1),
                resAStar.totalExplorados, resAStar.tiempoMs, Math.max(0, resAStar.camino.size() - 1),
                mejora
        );

        JOptionPane.showMessageDialog(this, mensaje, "Resultados Comparativa RA2 vs RA3", JOptionPane.INFORMATION_MESSAGE);
        requestFocusInWindow();
    }

    // -------------------------------------------------------------------------
    // 4. LIENZO DE RENDERIZADO GRÁFICO (Java 2D)
    // -------------------------------------------------------------------------
    private class TableroPanel extends JPanel {
        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            // Fondo negro
            g2.setColor(Color.BLACK);
            g2.fillRect(0, 0, getWidth(), getHeight());

            int filas = matrizMapa.length;
            int cols = matrizMapa[0].length;

            for (int f = 0; f < filas; f++) {
                for (int c = 0; c < cols; c++) {
                    int x = c * TAM_CELDA;
                    int y = f * TAM_CELDA;
                    Point pActual = new Point(f, c);

                    if (matrizMapa[f][c] == '#') {
                        // Dibujar Muro
                        g2.setColor(new Color(25, 25, 166));
                        g2.fillRect(x, y, TAM_CELDA, TAM_CELDA);
                        g2.setColor(new Color(45, 45, 255));
                        g2.drawRect(x, y, TAM_CELDA - 1, TAM_CELDA - 1);
                    } else {
                        // Dibujar nodos explorados por el algoritmo seleccionado
                        if (mostrarExploracion && ultimoResultado != null && ultimoResultado.nodosExplorados.contains(pActual)) {
                            g2.setColor(usarAEstrella ? new Color(31, 58, 46) : new Color(59, 35, 56));
                            g2.fillRect(x + 2, y + 2, TAM_CELDA - 4, TAM_CELDA - 4);
                        }

                        // Dibujar punto coleccionable
                        if (puntosRestantes.contains(pActual)) {
                            g2.setColor(new Color(255, 184, 108));
                            g2.fillOval(x + 13, y + 13, 8, 8);
                        }
                    }
                }
            }

            // Dibujar línea de la ruta calculada
            if (ultimoResultado != null && ultimoResultado.camino.size() > 1) {
                g2.setColor(usarAEstrella ? new Color(80, 250, 123) : new Color(255, 121, 198));
                g2.setStroke(new BasicStroke(3));
                for (int i = 0; i < ultimoResultado.camino.size() - 1; i++) {
                    Point p1 = ultimoResultado.camino.get(i);
                    Point p2 = ultimoResultado.camino.get(i + 1);
                    int x1 = p1.y * TAM_CELDA + TAM_CELDA / 2;
                    int y1 = p1.x * TAM_CELDA + TAM_CELDA / 2;
                    int x2 = p2.y * TAM_CELDA + TAM_CELDA / 2;
                    int y2 = p2.x * TAM_CELDA + TAM_CELDA / 2;
                    g2.drawLine(x1, y1, x2, y2);
                }
            }

            // Dibujar a Pac-Man (Círculo amarillo)
            g2.setColor(new Color(241, 250, 140));
            g2.fillOval(pacmanPos.y * TAM_CELDA + 4, pacmanPos.x * TAM_CELDA + 4, TAM_CELDA - 8, TAM_CELDA - 8);

            // Dibujar al Fantasma (Cuadrado rojo)
            g2.setColor(new Color(255, 85, 85));
            g2.fillRoundRect(fantasmaPos.y * TAM_CELDA + 5, fantasmaPos.x * TAM_CELDA + 5, TAM_CELDA - 10, TAM_CELDA - 10, 8, 8);
        }
    }

    public static void main(String[] args) {
        // Ejecutar la interfaz en el hilo seguro de eventos de Swing (EDT)
        SwingUtilities.invokeLater(() -> {
            PacmanApp app = new PacmanApp();
            app.setVisible(true);
        });
    }
}
