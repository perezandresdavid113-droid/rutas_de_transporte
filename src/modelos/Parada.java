package modelos;

public class Parada {
    public String nombre;
    public double latitud;
    public double longitud;
    public int tiempoEstimado; // Tiempo en minutos hasta la siguiente parada
    public String descripcion;
    
    // Puntero al siguiente Nodo de la lista ligada
    public Parada siguiente;

    public Parada() {
    }

    public Parada(String nombre, double latitud, double longitud, int tiempoEstimado, String descripcion) {
        this.nombre = nombre;
        this.latitud = latitud;
        this.longitud = longitud;
        this.tiempoEstimado = tiempoEstimado;
        this.descripcion = descripcion;
        this.siguiente = null;
    }
}