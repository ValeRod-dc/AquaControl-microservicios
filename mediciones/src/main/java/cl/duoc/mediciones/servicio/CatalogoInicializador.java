package cl.duoc.mediciones.servicio;

import java.util.List;

import cl.duoc.mediciones.modelo.Granja;
import cl.duoc.mediciones.modelo.PuntoMedicion;
import cl.duoc.mediciones.repositorio.GranjaRepository;
import cl.duoc.mediciones.repositorio.PuntoMedicionRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class CatalogoInicializador implements ApplicationRunner {

    private final GranjaRepository granjas;
    private final PuntoMedicionRepository puntos;

    public CatalogoInicializador(GranjaRepository granjas, PuntoMedicionRepository puntos) {
        this.granjas = granjas;
        this.puntos = puntos;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (granjas.count() != 0) return;

        for (int granjaNumero = 1; granjaNumero <= 3; granjaNumero++) {
            Granja granja = granjas.save(new Granja(
                    "G" + granjaNumero,
                    switch (granjaNumero) {
                        case 1 -> "Granja El Roble";
                        case 2 -> "Granja Los Aromos";
                        default -> "Granja La Esperanza";
                    }));
            for (int puntoNumero = 1; puntoNumero <= 4; puntoNumero++) {
                int secuencia = (granjaNumero - 1) * 4 + puntoNumero;
                String codigo = switch (secuencia) {
                    case 1 -> "A-1";
                    case 2 -> "A-2";
                    case 3 -> "G1-EST";
                    case 4 -> "G1-LIN";
                    case 5 -> "B-1";
                    case 6 -> "B-2";
                    case 7 -> "G2-EST";
                    case 8 -> "G2-LIN";
                    case 9 -> "C-1";
                    case 10 -> "C-2";
                    case 11 -> "G3-EST";
                    default -> "G3-LIN";
                };
                String nombrePunto = switch (secuencia) {
                    case 1 -> "Bebedero Galpón A-1";
                    case 2 -> "Bebedero Galpón A-2";
                    case 3 -> "Estanque Principal G1";
                    case 4 -> "Línea Distribución G1";
                    case 5 -> "Bebedero Galpón B-1";
                    case 6 -> "Bebedero Galpón B-2";
                    case 7 -> "Estanque Principal G2";
                    case 8 -> "Línea Distribución G2";
                    case 9 -> "Bebedero Galpón C-1";
                    case 10 -> "Bebedero Galpón C-2";
                    case 11 -> "Estanque Principal G3";
                    default -> "Línea Distribución G3";
                };
                String tipo = puntoNumero <= 2 ? "BEBEDERO" : puntoNumero == 3 ? "ESTANQUE" : "DISTRIBUCION";
                puntos.save(new PuntoMedicion(
                        granja,
                        codigo,
                        "Galpón " + (char) ('A' + granjaNumero - 1),
                        nombrePunto,
                        tipo));
            }
        }
    }
}
