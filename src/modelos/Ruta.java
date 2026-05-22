package modelos;

public class Ruta {
    public String nombreRuta;
    public Parada cabeza; // Inicio de nuestra lista ligada

    public Ruta() {
        this.nombreRuta = "Contemporary Madrid";
        this.cabeza = null;
    }

    public Ruta(String nombreRuta) {
        this.nombreRuta = nombreRuta;
        this.cabeza = null;
    }

    // Agregar parada al final de la lista
    public void agregarParada(String nombre, double latitud, double longitud, int tiempo, String desc) {
        Parada nueva = new Parada(nombre, latitud, longitud, tiempo, desc);
        if (cabeza == null) {
            cabeza = nueva;
        } else {
            Parada actual = cabeza;
            while (actual.siguiente != null) {
                actual = actual.siguiente;
            }
            actual.siguiente = nueva;
        }
    }

    // Eliminar parada buscando por su coincidencia de nombre
    public boolean eliminarParada(String nombre) {
        if (cabeza == null) return false;

        if (cabeza.nombre.equalsIgnoreCase(nombre)) {
            cabeza = cabeza.siguiente;
            return true;
        }

        Parada actual = cabeza;
        while (actual.siguiente != null && !actual.siguiente.nombre.equalsIgnoreCase(nombre)) {
            actual = actual.siguiente;
        }

        if (actual.siguiente != null) {
            actual.siguiente = actual.siguiente.siguiente;
            return true;
        }
        return false;
    }

    // Buscar nodo específico de la lista
    public Parada buscarParada(String nombre) {
        Parada actual = cabeza;
        while (actual != null) {
            if (actual.nombre.equalsIgnoreCase(nombre)) {
                return actual;
            }
            actual = actual.siguiente;
        }
        return null;
    }

    // Calcula la distancia euclidiana total acumulada recorriendo los nodos secuencialmente
    public double calcularDistanciaTotal() {
        double distanciaTotal = 0;
        if (cabeza == null || cabeza.siguiente == null) return distanciaTotal;

        Parada actual = cabeza;
        while (actual.siguiente != null) {
            double x1 = actual.latitud;
            double y1 = actual.longitud;
            double x2 = actual.siguiente.latitud;
            double y2 = actual.siguiente.longitud;

            distanciaTotal += Math.sqrt(Math.pow(x2 - x1, 2) + Math.pow(y2 - y1, 2));
            actual = actual.siguiente;
        }
        return distanciaTotal;
    }

    // Requerimiento IUE: Pararse en una estación y sumar los tiempos de viaje que faltan
    public int calcularTiempoRestante(String nombreEstacionActual) {
        int tiempoRestante = 0;
        Parada actual = buscarParada(nombreEstacionActual);

        if (actual != null) {
            actual = actual.siguiente; // Comenzamos a contar la sumatoria desde la siguiente parada
            while (actual != null) {
                tiempoRestante += actual.tiempoEstimado;
                actual = actual.siguiente;
            }
        }
        return tiempoRestante;
    }
}