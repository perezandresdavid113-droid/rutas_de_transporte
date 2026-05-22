import java.awt.BorderLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.File;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JToolBar;
import javax.swing.JTree;
import javax.swing.WindowConstants;
import javax.swing.event.MouseInputListener;
import javax.swing.event.TreeSelectionEvent;
import javax.swing.event.TreeSelectionListener;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeModel;

import org.jxmapviewer.JXMapViewer;
import org.jxmapviewer.input.PanMouseInputListener;
import org.jxmapviewer.input.ZoomMouseWheelListenerCursor;
import org.jxmapviewer.viewer.DefaultTileFactory;
import org.jxmapviewer.viewer.DefaultWaypoint;
import org.jxmapviewer.viewer.GeoPosition;
import org.jxmapviewer.viewer.TileFactoryInfo;
import org.jxmapviewer.viewer.Waypoint;
import org.jxmapviewer.viewer.WaypointPainter;

import com.fasterxml.jackson.databind.ObjectMapper;

public class FrmRutaMapa extends JFrame {

    // === CLASE PARA CADA PARADA ===
    public static class Parada {
        public String nombre;
        public double latitud;
        public double longitud;
        public int tiempoEstimado; 
        public String description; // Atributo mapeado del JSON

        public Parada() {} 

        public Parada(String nombre, double latitud, double longitud, int tiempoEstimado, String description) {
            this.nombre = nombre;
            this.latitud = latitud;
            this.longitud = longitud;
            this.tiempoEstimado = tiempoEstimado;
            this.description = description;
        }
    }

    // === NODOS PARA LA LISTA LIGADA ===
    class NodoParada {
        Parada datos;
        NodoParada siguiente;

        public NodoParada(Parada datos) {
            this.datos = datos;
            this.siguiente = null;
        }
    }

    // === CONTROLADOR DE LA LISTA LIGADA ===
    class ListaLigadaParadas {
        NodoParada cabeza = null;

        public void insertarAlFinal(Parada nuevaParada) {
            NodoParada nuevo = new NodoParada(nuevaParada);
            if (cabeza == null) {
                cabeza = nuevo;
            } else {
                NodoParada temp = cabeza;
                while (temp.siguiente != null) {
                    temp = temp.siguiente;
                }
                temp.siguiente = nuevo;
            }
        }

        public NodoParada buscar(String nombre) {
            NodoParada temp = cabeza;
            while (temp != null) {
                if (temp.datos.nombre.equalsIgnoreCase(nombre)) {
                    return temp;
                }
                temp = temp.siguiente;
            }
            return null;
        }

        public void eliminar(String nombre) {
            if (cabeza == null) return;
            if (cabeza.datos.nombre.equalsIgnoreCase(nombre)) {
                cabeza = cabeza.siguiente;
                return;
            }
            NodoParada temp = cabeza;
            while (temp.siguiente != null && !temp.siguiente.datos.nombre.equalsIgnoreCase(nombre)) {
                temp = temp.siguiente;
            }
            if (temp.siguiente != null) {
                temp.siguiente = temp.siguiente.siguiente;
            }
        }

        public void vaciar() {
            cabeza = null;
        }

        public int calcularTiempoRestanteDesde(String nombreParada) {
            NodoParada temp = cabeza;
            boolean encontrado = false;
            int estacionesRestantes = 0;

            while (temp != null) {
                if (temp.datos.nombre.equalsIgnoreCase(nombreParada)) {
                    encontrado = true;
                }
                if (encontrado) {
                    estacionesRestantes++;
                }
                temp = temp.siguiente;
            }
            return Math.max(0, (estacionesRestantes - 1) * 10);
        }

        public double calcularDistanciaTotal() {
            double distanciaTotal = 0;
            if (cabeza == null || cabeza.siguiente == null) return distanciaTotal;

            NodoParada actual = cabeza;
            while (actual.siguiente != null) {
                distanciaTotal += calcularHaversine(
                    actual.datos.latitud, actual.datos.longitud,
                    actual.siguiente.datos.latitud, actual.siguiente.datos.longitud
                );
                actual = actual.siguiente;
            }
            return distanciaTotal;
        }

        private double calcularHaversine(double lat1, double lon1, double lat2, double lon2) {
            double R = 6371; 
            double dLat = Math.toRadians(lat2 - lat1);
            double dLon = Math.toRadians(lon2 - lon1);
            double a = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
                       Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) *
                       Math.sin(dLon / 2) * Math.sin(dLon / 2);
            double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
            return R * c;
        }
    }

    private JTree arbolRutas;
    private DefaultMutableTreeNode nodoRaiz;
    private JXMapViewer visorMapa;
    private ListaLigadaParadas listaParadas;
    private final String RUTA_ARCHIVO_JSON = System.getProperty("user.dir") + "/src/datos/rutas.json";

    public FrmRutaMapa() {
        setSize(1000, 650);
        setTitle("Gestión de Rutas Urbanas - Madrid Histórico (IUE)");
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);

        listaParadas = new ListaLigadaParadas();
        visorMapa = new JXMapViewer();

        TileFactoryInfo info = new TileFactoryInfo(1, 15, 17, 256, true, true, 
                "https://tile.openstreetmap.org", "x", "y", "z") {
            @Override
            public String getTileUrl(int x, int y, int zoom) {
                return "https://tile.openstreetmap.org/" + (17 - zoom) + "/" + x + "/" + y + ".png";
            }
        };

        visorMapa.setTileFactory(new DefaultTileFactory(info));

        MouseInputListener mia = new PanMouseInputListener(visorMapa);
        visorMapa.addMouseListener(mia);
        visorMapa.addMouseMotionListener(mia);
        visorMapa.addMouseWheelListener(new ZoomMouseWheelListenerCursor(visorMapa));

        // Barra de herramientas superior
        JToolBar barraHerramientas = new JToolBar();
        JButton btnAgregar = new JButton("Agregar Parada");
        JButton btnModificar = new JButton("Modificar Parada");
        JButton btnEliminar = new JButton("Eliminar Parada");
        JButton btnDistancia = new JButton("Calcular Distancia");
        JButton btnGuardar = new JButton("Guardar Ruta JSON");
        JButton btnCargar = new JButton("Cargar Ruta JSON");

        barraHerramientas.add(btnAgregar);
        barraHerramientas.add(btnModificar);
        barraHerramientas.add(btnEliminar);
        barraHerramientas.add(btnDistancia);
        barraHerramientas.add(btnGuardar);
        barraHerramientas.add(btnCargar);

        // Árbol lateral
        nodoRaiz = new DefaultMutableTreeNode("Ruta Turística Madrid Centro");
        arbolRutas = new JTree(nodoRaiz);
        
        arbolRutas.addTreeSelectionListener(new TreeSelectionListener() {
            @Override
            public void valueChanged(TreeSelectionEvent e) {
                actualizarUbicacionMapa();
            }
        });

        // ASIGNACIÓN DIRECTA DE LISTENERS PARA EVITAR ERROR COMPILACIÓN
        btnAgregar.addActionListener(e -> {
            String nombre = JOptionPane.showInputDialog("Nombre de la nueva estación:");
            if (nombre != null && !nombre.trim().isEmpty()) {
                try {
                    double lat = Double.parseDouble(JOptionPane.showInputDialog("Digite la Latitud exacta:"));
                    double lon = Double.parseDouble(JOptionPane.showInputDialog("Digite la Longitud exacta:"));
                    String desc = JOptionPane.showInputDialog("Descripción corta de la parada:");

                    Parada nueva = new Parada(nombre, lat, lon, 10, desc == null ? "" : desc);
                    listaParadas.insertarAlFinal(nueva);
                    actualizarArbolVisual();
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(this, "Las coordenadas ingresadas no son válidas.");
                }
            }
        });

        btnModificar.addActionListener(e -> {
            DefaultMutableTreeNode seleccionado = (DefaultMutableTreeNode) arbolRutas.getLastSelectedPathComponent();
            if (seleccionado != null && seleccionado != nodoRaiz) {
                NodoParada nodo = listaParadas.buscar(seleccionado.toString());
                if (nodo != null) {
                    String nNombre = JOptionPane.showInputDialog("Nuevo Nombre:", nodo.datos.nombre);
                    if (nNombre != null && !nNombre.trim().isEmpty()) {
                        try {
                            nodo.datos.nombre = nNombre;
                            nodo.datos.latitud = Double.parseDouble(JOptionPane.showInputDialog("Nueva Latitud:", nodo.datos.latitud));
                            nodo.datos.longitud = Double.parseDouble(JOptionPane.showInputDialog("Nueva Longitud:", nodo.datos.longitud));
                            nodo.datos.description = JOptionPane.showInputDialog("Nueva Descripción:", nodo.datos.description);
                            actualizarArbolVisual();
                        } catch (Exception ex) {
                            JOptionPane.showMessageDialog(this, "Datos numéricos inválidos.");
                        }
                    }
                }
            } else {
                JOptionPane.showMessageDialog(this, "Seleccione una estación en el árbol lateral.");
            }
        });

        btnEliminar.addActionListener(e -> {
            DefaultMutableTreeNode seleccionado = (DefaultMutableTreeNode) arbolRutas.getLastSelectedPathComponent();
            if (seleccionado != null && seleccionado != nodoRaiz) {
                listaParadas.eliminar(seleccionado.toString());
                actualizarArbolVisual();
                visorMapa.setOverlayPainter(null);
                visorMapa.repaint();
            } else {
                JOptionPane.showMessageDialog(this, "Selecciona la estación que deseas borrar.");
            }
        });

        btnDistancia.addActionListener(e -> {
            JOptionPane.showMessageDialog(this, "Distancia total aproximada recorrida por la línea: " + 
                    String.format("%.2f", listaParadas.calcularDistanciaTotal()) + " km");
        });

        btnGuardar.addActionListener(e -> guardarRutaEnJson());
        btnCargar.addActionListener(e -> cargarRutaDesdeJson());

        JScrollPane scrollArbol = new JScrollPane(arbolRutas);
        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, scrollArbol, visorMapa);
        splitPane.setDividerLocation(260);

        getContentPane().add(barraHerramientas, BorderLayout.NORTH);
        getContentPane().add(splitPane, BorderLayout.CENTER);

        visorMapa.setZoom(5);
        visorMapa.setAddressLocation(new GeoPosition(40.416775, -3.703790));

        cargarParadasAnexadas();
    }

    private void cargarParadasAnexadas() {
        listaParadas.vaciar();
        listaParadas.insertarAlFinal(new Parada("1. Neptuno", 40.4158, -3.6932, 10, "Inicio de la ruta turística monumental en la Plaza de Neptuno."));
        listaParadas.insertarAlFinal(new Parada("2. Puerta de Alcalá", 40.4199, -3.6888, 10, "Monumento histórico neoclásico junto al Parque del Retiro."));
        listaParadas.insertarAlFinal(new Parada("3. Casa Árabe", 40.4203, -3.6811, 10, "Centro cultural y arquitectónico mudéjar."));
        listaParadas.insertarAlFinal(new Parada("4. Goya", 40.4251, -3.6741, 10, "Exclusiva zona comercial y residencial del distrito de Salamanca."));
        listaParadas.insertarAlFinal(new Parada("5. Plaza de Toros", 40.4321, -3.6633, 10, "Histórica plaza de Las Ventas de Madrid."));
        listaParadas.insertarAlFinal(new Parada("6. Colón", 40.4252, -3.6906, 10, "Plaza monumental con bandera conmemorativa gigante."));
        listaParadas.insertarAlFinal(new Parada("7. Bilbao", 40.4290, -3.7021, 10, "Zona tradicional de cafés, ocio y encuentro juvenil madrileño."));
        listaParadas.insertarAlFinal(new Parada("8. Malasaña", 40.4262, -3.7042, 10, "Barrio bohemio y epicentro histórico del movimiento contracultural."));
        listaParadas.insertarAlFinal(new Parada("9. Callao", 40.4197, -3.7058, 10, "Plaza céntrica comercial de alta afluencia de teatros y cines."));
        listaParadas.insertarAlFinal(new Parada("10. Gran Vía", 40.4196, -3.7013, 10, "Punto final de llegada de nuestra arteria principal del recorrido."));

        actualizarArbolVisual();
    }

    private void actualizarArbolVisual() {
        DefaultTreeModel modelo = (DefaultTreeModel) arbolRutas.getModel();
        nodoRaiz.removeAllChildren();
        NodoParada temp = listaParadas.cabeza;
        while (temp != null) {
            nodoRaiz.add(new DefaultMutableTreeNode(temp.datos.nombre));
            temp = temp.siguiente;
        }
        modelo.reload();
    }

    private void actualizarUbicacionMapa() {
        DefaultMutableTreeNode seleccionado = (DefaultMutableTreeNode) arbolRutas.getLastSelectedPathComponent();
        if (seleccionado != null && seleccionado != nodoRaiz) {
            String nombreParada = seleccionado.toString();
            NodoParada nodo = listaParadas.buscar(nombreParada);

            if (nodo != null) {
                GeoPosition pos = new GeoPosition(nodo.datos.latitud, nodo.datos.longitud);
                visorMapa.setZoom(3);
                visorMapa.setAddressLocation(pos);

                Set<Waypoint> puntos = new HashSet<>();
                puntos.add(new DefaultWaypoint(pos));
                WaypointPainter<Waypoint> pintor = new WaypointPainter<>();
                pintor.setWaypoints(puntos);
                visorMapa.setOverlayPainter(pintor);

                int tiempoRestante = listaParadas.calcularTiempoRestanteDesde(nombreParada);
                String mensajeTiempo = (tiempoRestante == 0) 
                        ? "¡Ya te encuentras en el destino final!" 
                        : "Tiempo restante hasta la estación Gran Vía: " + tiempoRestante + " minutos.";

                JOptionPane.showMessageDialog(this,
                        "Estación Seleccionada: " + nodo.datos.nombre + "\n" +
                        "Coordenadas: (" + nodo.datos.latitud + ", " + nodo.datos.longitud + ")\n" +
                        "Intro Informativa: " + nodo.datos.description + "\n\n" +
                        "⏱️ " + mensajeTiempo,
                        "Información de Tránsito de la Parada",
                        JOptionPane.INFORMATION_MESSAGE);
            }
        }
    }

    private void guardarRutaEnJson() {
        try {
            List<Parada> temporales = new ArrayList<>();
            NodoParada aux = listaParadas.cabeza;
            while (aux != null) {
                temporales.add(aux.datos);
                aux = aux.siguiente;
            }
            File archivo = new File(RUTA_ARCHIVO_JSON);
            archivo.getParentFile().mkdirs(); 
            
            ObjectMapper mapper = new ObjectMapper();
            mapper.writerWithDefaultPrettyPrinter().writeValue(archivo, temporales);
            JOptionPane.showMessageDialog(this, "¡Ruta exportada de manera exitosa en JSON!\nUbicada en: " + RUTA_ARCHIVO_JSON);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error al escribir el archivo JSON: " + ex.getMessage());
        }
    }

    private void cargarRutaDesdeJson() {
        try {
            File archivo = new File(RUTA_ARCHIVO_JSON);
            if (!archivo.exists()) {
                JOptionPane.showMessageDialog(this, "No existe un archivo JSON previo para cargar.");
                return;
            }
            ObjectMapper mapper = new ObjectMapper();
            Parada[] cargadas = mapper.readValue(archivo, Parada[].class);

            listaParadas.vaciar();
            for (Parada p : cargadas) {
                listaParadas.insertarAlFinal(p);
            }
            actualizarArbolVisual();
            JOptionPane.showMessageDialog(this, "¡Información del archivo JSON cargada exitosamente a la Lista Ligada!");
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error al importar el archivo JSON: " + ex.getMessage());
        }
    }
}