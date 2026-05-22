package servicios;

import java.io.File;
import java.util.HashSet;
import java.util.Set;
import javax.swing.JOptionPane;
import modelos.Ruta;
import modelos.Parada;
import org.jxmapviewer.JXMapViewer;
import org.jxmapviewer.viewer.DefaultWaypoint;
import org.jxmapviewer.viewer.GeoPosition;
import org.jxmapviewer.viewer.Waypoint;
import org.jxmapviewer.viewer.WaypointPainter;
import com.fasterxml.jackson.databind.ObjectMapper;

public class RutaServicio {
    private Ruta rutaActual;
    private final String RUTA_ARCHIVO = System.getProperty("user.dir") + "/src/datos/DivisionPolitica.json";

    public RutaServicio() {
        this.rutaActual = new Ruta("Contemporary Madrid");
    }

    public Ruta getRutaActual() {
        return this.rutaActual;
    }

    // Cargar datos usando Jackson ObjectMapper mapeándolo a nuestra estructura dinámica
    public void cargarRutaDesdeJson() {
        ObjectMapper mapper = new ObjectMapper();
        try {
            File archivo = new File(RUTA_ARCHIVO);
            if (archivo.exists()) {
                // Leemos el archivo JSON directamente con la librería de Jackson
                this.rutaActual = mapper.readValue(archivo, Ruta.class);
            } else {
                inicializarRutaPorDefecto();
            }
        } catch (Exception e) {
            System.out.println("Error al mapear con Jackson: " + e.getMessage());
            inicializarRutaPorDefecto();
        }
    }

    // Guardar datos serializando la lista ligada completa con Jackson
    public void guardarRutaEnJson() {
        ObjectMapper mapper = new ObjectMapper();
        try {
            File archivo = new File(RUTA_ARCHIVO);
            mapper.writerWithDefaultPrettyPrinter().writeValue(archivo, this.rutaActual);
        } catch (Exception e) {
            JOptionPane.showMessageDialog(null, "Error al guardar el archivo JSON: " + e.getMessage());
        }
    }

    // Carga inicial del mapa de Madrid tal como aparece en la evaluación de la IUE si no hay JSON previo
    private void inicializarRutaPorDefecto() {
        this.rutaActual = new Ruta("Contemporary Madrid");
        // Datos geográficos de Madrid reales para el visor web
        rutaActual.agregarParada("NEPTUNO", 40.4152, -3.6937, 10, "Punto de salida turístico");
        rutaActual.agregarParada("PUERTA DE ALCALA", 40.4199, -3.6887, 10, "Monumento Histórico");
        rutaActual.agregarParada("CASA ARABE", 40.4211, -3.6811, 10, "Centro de exposiciones cultural");
        rutaActual.agregarParada("GOYA", 40.4245, -3.6789, 10, "Distrito comercial y tiendas");
    }

    // Dibuja visualmente los marcadores e hilos de la lista ligada sobre el mapa de OpenStreetMap
    public void actualizarMapaVisual(JXMapViewer visorMapa) {
        if (visorMapa == null) return;

        Set<Waypoint> marcadores = new HashSet<>();
        Parada actual = rutaActual.cabeza;

        if (actual == null) {
            // Si la ruta está vacía, centramos el mapa en el centro de Madrid de forma estática
            visorMapa.setAddressLocation(new GeoPosition(40.4167, -3.7037));
            visorMapa.setZoom(5);
            return;
        }

        // Recorrer la lista ligada para extraer las latitudes y longitudes reales
        while (actual != null) {
            GeoPosition puntoGeo = new GeoPosition(actual.latitud, actual.longitud);
            marcadores.add(new DefaultWaypoint(puntoGeo));
            
            // Centramos automáticamente la pantalla en el primer nodo de la lista ligada
            if (actual == rutaActual.cabeza) {
                visorMapa.setAddressLocation(puntoGeo);
                visorMapa.setZoom(4); // Nivel de acercamiento óptimo para las calles
            }
            actual = actual.siguiente;
        }

        // Pintar los marcadores (waypoints) sobre el JXMapViewer
        WaypointPainter<Waypoint> pintorMarcadores = new WaypointPainter<>();
        pintorMarcadores.setWaypoints(marcadores);
        visorMapa.setOverlayPainter(pintorMarcadores);
        visorMapa.repaint();
    }
}