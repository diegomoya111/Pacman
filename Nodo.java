import java.awt.Point;

/**
 * Representa un estado/casilla dentro de los algoritmos de búsqueda (BFS y A*).
 * Implementa Comparable para poder ordenarse automáticamente en una PriorityQueue
 * según su coste total estimado f(n) = g(n) + h(n).
 */
public class Nodo implements Comparable<Nodo> {
    public Point posicion; // Coordenadas (fila, columna) en el tablero
    public Nodo padre;       // Referencia al nodo anterior para reconstruir la ruta
    public int g;            // Coste real acumulado desde el origen (fantasma)
    public int h;            // Estimación heurística hasta el objetivo (Pac-Man)
    public int f;            // Coste total: f = g + h

    // Constructor para el algoritmo A* (con costes)
    public Nodo(Point posicion, Nodo padre, int g, int h) {
        this.posicion = posicion;
        this.padre = padre;
        this.g = g;
        this.h = h;
        this.f = g + h;
    }

    // Constructor simplificado para el algoritmo exacto BFS (sin heurística)
    public Nodo(Point posicion, Nodo padre) {
        this(posicion, padre, 0, 0);
    }

    /**
     * Define el criterio de ordenación en la PriorityQueue (Min-Heap).
     * Siempre tendrá prioridad el nodo con menor coste total 'f'.
     * En caso de empate, se prioriza el que esté más cerca del objetivo (menor 'h').
     */
    @Override
    public int compareTo(Nodo otro) {
        if (this.f != otro.f) {
            return Integer.compare(this.f, otro.f);
        }
        return Integer.compare(this.h, otro.h);
    }
}