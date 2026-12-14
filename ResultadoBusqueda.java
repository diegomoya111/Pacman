import java.awt.Point;
import java.util.List;
import java.util.Set;

/**
 * Clase auxiliar (DTO) que encapsula el resultado de ejecutar un algoritmo de búsqueda,
 * incluyendo las métricas necesarias para comparar RA2 (Exacto) vs RA3 (Heurístico).
 */
public class ResultadoBusqueda {
    public List<Point> camino;        // Lista ordenada de pasos desde el fantasma hasta Pac-Man
    public Set<Point> nodosExplorados;// Conjunto de casillas analizadas (para pintarlas en pantalla)
    public int totalExplorados;       // Número total de nodos evaluados
    public double tiempoMs;           // Tiempo de ejecución en milisegundos

    public ResultadoBusqueda(List<Point> camino, Set<Point> nodosExplorados, int totalExplorados, double tiempoMs) {
        this.camino = camino;
        this.nodosExplorados = nodosExplorados;
        this.totalExplorados = totalExplorados;
        this.tiempoMs = tiempoMs;
    }
}