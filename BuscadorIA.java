import java.awt.Point;
import java.util.*;

/**
 * Motor de Inteligencia Artificial del proyecto.
 * Contiene las dos estrategias algorítmicas requeridas:
 *  - RA2: Búsqueda en Anchura (BFS) -> Algoritmo exacto no informado.
 *  - RA3: Algoritmo A* (A-Estrella) -> Programación heurística informada.
 */
public class BuscadorIA {

    /**
     * ALGORITMO EXACTO (RA2): Búsqueda en Anchura (Breadth-First Search).
     * Utiliza una Cola FIFO (ArrayDeque) para explorar por niveles concéntricos.
     * Garantiza el camino más corto en grafos sin pesos, pero explora "a ciegas".
     */
    public static ResultadoBusqueda buscarCaminoBFS(Map<Point, List<Point>> grafo, Point inicio, Point objetivo) {
        long tInicio = System.nanoTime();

        Queue<Nodo> cola = new ArrayDeque<>();      // Cola FIFO con inserción/extracción O(1)
        Set<Point> visitados = new HashSet<>();     // Conjunto Hash para evitar ciclos en O(1)
        int contadorExplorados = 0;

        cola.add(new Nodo(inicio, null));
        visitados.add(inicio);

        while (!cola.isEmpty()) {
            Nodo actual = cola.poll();
            contadorExplorados++;

            // Si hemos alcanzado a Pac-Man, reconstruimos el camino hacia atrás
            if (actual.posicion.equals(objetivo)) {
                long tFin = System.nanoTime();
                double tiempoMs = (tFin - tInicio) / 1_000_000.0;
                return new ResultadoBusqueda(reconstruirCamino(actual), visitados, contadorExplorados, tiempoMs);
            }

            // Expandir todos los vecinos conectados en el grafo
            List<Point> vecinos = grafo.getOrDefault(actual.posicion, Collections.emptyList());
            for (Point vecino : vecinos) {
                if (!visitados.contains(vecino)) {
                    visitados.add(vecino);
                    cola.add(new Nodo(vecino, actual));
                }
            }
        }

        long tFin = System.nanoTime();
        return new ResultadoBusqueda(new ArrayList<>(), visitados, contadorExplorados, (tFin - tInicio) / 1_000_000.0);
    }

    /**
     * FUNCIÓN HEURÍSTICA h(n): Distancia Manhattan.
     * Calcula la distancia ortogonal (sin diagonales) entre dos puntos.
     * Es una heurística ADMISIBLE porque nunca sobreestima el coste real en una cuadrícula.
     */
    public static int heuristicaManhattan(Point a, Point b) {
        return Math.abs(a.x - b.x) + Math.abs(a.y - b.y);
    }

    /**
     * PROGRAMACIÓN HEURÍSTICA (RA3): Algoritmo A* (A-Estrella).
     * Utiliza una Cola de Prioridad (PriorityQueue) ordenada por f(n) = g(n) + h(n).
     * Dirige la búsqueda hacia Pac-Man evitando explorar ramas innecesarias.
     */
    public static ResultadoBusqueda buscarCaminoAEstrella(Map<Point, List<Point>> grafo, Point inicio, Point objetivo) {
        long tInicio = System.nanoTime();

        PriorityQueue<Nodo> abiertos = new PriorityQueue<>(); // Montículo binario O(log n)
        Set<Point> cerrados = new HashSet<>();              // Nodos ya evaluados definitivamente
        Map<Point, Integer> mejorCosteG = new HashMap<>();  // Guarda el mejor coste 'g' conocido por casilla
        int contadorExplorados = 0;

        int hInicial = heuristicaManhattan(inicio, objetivo);
        abiertos.add(new Nodo(inicio, null, 0, hInicial));
        mejorCosteG.put(inicio, 0);

        while (!abiertos.isEmpty()) {
            Nodo actual = abiertos.poll();

            // Si ya procesamos esta casilla con un coste menor, la ignoramos
            if (cerrados.contains(actual.posicion)) {
                continue;
            }

            cerrados.add(actual.posicion);
            contadorExplorados++;

            // Si alcanzamos a Pac-Man, devolvemos la ruta óptima
            if (actual.posicion.equals(objetivo)) {
                long tFin = System.nanoTime();
                double tiempoMs = (tFin - tInicio) / 1_000_000.0;
                return new ResultadoBusqueda(reconstruirCamino(actual), cerrados, contadorExplorados, tiempoMs);
            }

            // Evaluar los vecinos aplicando la función heurística
            List<Point> vecinos = grafo.getOrDefault(actual.posicion, Collections.emptyList());
            for (Point vecino : vecinos) {
                if (cerrados.contains(vecino)) {
                    continue;
                }

                int nuevoG = actual.g + 1; // Cada paso cuesta 1 unidad
                if (nuevoG < mejorCosteG.getOrDefault(vecino, Integer.MAX_VALUE)) {
                    mejorCosteG.put(vecino, nuevoG);
                    int h = heuristicaManhattan(vecino, objetivo);
                    abiertos.add(new Nodo(vecino, actual, nuevoG, h));
                }
            }
        }

        long tFin = System.nanoTime();
        return new ResultadoBusqueda(new ArrayList<>(), cerrados, contadorExplorados, (tFin - tInicio) / 1_000_000.0);
    }

    /**
     * Método auxiliar que recorre los punteros 'padre' desde el objetivo hasta el origen
     * y los invierte para obtener la ruta en orden de ejecución.
     */
    private static List<Point> reconstruirCamino(Nodo nodoFinal) {
        LinkedList<Point> camino = new LinkedList<>();
        Nodo actual = nodoFinal;
        while (actual != null) {
            camino.addFirst(actual.posicion);
            actual = actual.padre;
        }
        return camino;
    }
}