package cl.duoc.mediciones.servicio;

import cl.duoc.mediciones.repositorio.PuntoMedicionRepository;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "mediciones.simulador.enabled", havingValue = "true", matchIfMissing = true)
public class SimuladorMediciones {

    private final PuntoMedicionRepository puntos;
    private final MedicionService mediciones;

    public SimuladorMediciones(PuntoMedicionRepository puntos, MedicionService mediciones) {
        this.puntos = puntos;
        this.mediciones = mediciones;
    }

    @Scheduled(
            fixedRateString = "${mediciones.simulador.intervalo-ms:300000}",
            initialDelayString = "${mediciones.simulador.intervalo-ms:300000}")
    public void generarMediciones() {
        puntos.findAll().forEach(mediciones::crearSimulada);
    }
}
