package cl.duoc.granjaspuntos.servicio;

import java.math.BigDecimal;
import java.util.List;

import cl.duoc.granjaspuntos.modelo.Granja;
import cl.duoc.granjaspuntos.modelo.PuntoMedicion;
import cl.duoc.granjaspuntos.repositorio.GranjaRepository;
import cl.duoc.granjaspuntos.repositorio.PuntoMedicionRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class CatalogoInicializador implements ApplicationRunner {

    private record SemillaGranja(String codigo, String nombre, String ubicacion, String latitud, String longitud) {
    }

    private record SemillaPunto(String codigo, String nombre, String galpon, String tipo) {
    }

    private static final List<SemillaGranja> GRANJAS = List.of(
            new SemillaGranja("G1", "Granja El Roble", "Melipilla", "-33.684300", "-71.216100"),
            new SemillaGranja("G2", "Granja Los Aromos", "San Antonio", "-33.594600", "-71.614400"),
            new SemillaGranja("G3", "Granja La Esperanza", "Talagante", "-33.663400", "-71.663700"));

    private static final List<SemillaPunto> PUNTOS = List.of(
            new SemillaPunto("A-1", "Bebedero Galpón A-1", "Galpón A", "BEBEDERO"),
            new SemillaPunto("A-2", "Bebedero Galpón A-2", "Galpón A", "BEBEDERO"),
            new SemillaPunto("G1-EST", "Estanque Principal G1", "Galpón A", "ESTANQUE"),
            new SemillaPunto("G1-LIN", "Línea Distribución G1", "Galpón A", "DISTRIBUCION"),
            new SemillaPunto("B-1", "Bebedero Galpón B-1", "Galpón B", "BEBEDERO"),
            new SemillaPunto("B-2", "Bebedero Galpón B-2", "Galpón B", "BEBEDERO"),
            new SemillaPunto("G2-EST", "Estanque Principal G2", "Galpón B", "ESTANQUE"),
            new SemillaPunto("G2-LIN", "Línea Distribución G2", "Galpón B", "DISTRIBUCION"),
            new SemillaPunto("C-1", "Bebedero Galpón C-1", "Galpón C", "BEBEDERO"),
            new SemillaPunto("C-2", "Bebedero Galpón C-2", "Galpón C", "BEBEDERO"),
            new SemillaPunto("G3-EST", "Estanque Principal G3", "Galpón C", "ESTANQUE"),
            new SemillaPunto("G3-LIN", "Línea Distribución G3", "Galpón C", "DISTRIBUCION"));

    private final GranjaRepository granjas;
    private final PuntoMedicionRepository puntos;

    public CatalogoInicializador(GranjaRepository granjas, PuntoMedicionRepository puntos) {
        this.granjas = granjas;
        this.puntos = puntos;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (granjas.count() != 0) {
            return;
        }

        for (int granjaIndice = 0; granjaIndice < GRANJAS.size(); granjaIndice++) {
            SemillaGranja semilla = GRANJAS.get(granjaIndice);
            Granja granja = granjas.save(new Granja(
                    semilla.codigo(),
                    semilla.nombre(),
                    semilla.ubicacion(),
                    new BigDecimal(semilla.latitud()),
                    new BigDecimal(semilla.longitud())));

            int offset = granjaIndice * 4;
            for (int puntoIndice = 0; puntoIndice < 4; puntoIndice++) {
                SemillaPunto punto = PUNTOS.get(offset + puntoIndice);
                puntos.save(new PuntoMedicion(
                        granja,
                        punto.codigo(),
                        punto.nombre(),
                        punto.galpon(),
                        punto.tipo()));
            }
        }
    }
}
