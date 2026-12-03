package cl.duoc.mediciones.servicio;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

import cl.duoc.mediciones.error.ConflictoOperacionException;
import cl.duoc.mediciones.error.RecursoNoEncontradoException;
import cl.duoc.mediciones.modelo.Medicion;
import cl.duoc.mediciones.repositorio.MedicionRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class EvidenciaService {

    private static final Set<String> EXTENSIONES_PERMITIDAS =
            Set.of(".jpg", ".jpeg", ".png", ".webp");
    private static final long TAMANO_MAXIMO = 5 * 1024 * 1024;

    private final MedicionRepository mediciones;
    private final Path directorio;
    private final AlcancePuntosService alcance;

    public EvidenciaService(
            MedicionRepository mediciones,
            AlcancePuntosService alcance,
            @Value("${mediciones.evidencia.directorio}") String directorio) {
        this.mediciones = mediciones;
        this.alcance = alcance;
        this.directorio = Path.of(directorio).toAbsolutePath().normalize();
    }

    @Transactional
    public String subir(Long medicionId, MultipartFile archivo, Jwt jwt) {
        Medicion medicion = obtenerVisible(medicionId, jwt);
        validar(archivo);

        try {
            Files.createDirectories(directorio);
            String original = archivo.getOriginalFilename() == null
                    ? "" : archivo.getOriginalFilename();
            String extension = extension(original).toLowerCase(Locale.ROOT);
            String nombre = medicionId + "-" + UUID.randomUUID() + extension;
            Path destino = directorio.resolve(nombre).normalize();
            Files.copy(archivo.getInputStream(), destino, StandardCopyOption.REPLACE_EXISTING);

            String uri = "/api/v1/mediciones/" + medicionId + "/evidencia";
            medicion.setEvidenciaUri(uri);
            mediciones.save(medicion);
            eliminarEvidenciasAnteriores(medicionId, destino);
            return uri;
        } catch (IOException ex) {
            throw new ConflictoOperacionException("No fue posible guardar la evidencia");
        }
    }

    @Transactional(readOnly = true)
    public Resource descargar(Long medicionId, Jwt jwt) {
        Medicion medicion = obtenerVisible(medicionId, jwt);
        if (medicion.getEvidenciaUri() == null) {
            throw new RecursoNoEncontradoException("La medición no tiene evidencia fotográfica");
        }

        try {
            Resource archivo = listarArchivos(medicionId);
            if (!archivo.exists() || !archivo.isReadable()) {
                throw new RecursoNoEncontradoException("Evidencia fotográfica no encontrada");
            }
            return archivo;
        } catch (IOException ex) {
            throw new ConflictoOperacionException("No fue posible leer la evidencia");
        }
    }

    public MediaType tipoContenido(Resource recurso) {
        String nombre = recurso.getFilename();
        if (nombre != null) {
            String extension = extension(nombre);
            if (".png".equals(extension)) return MediaType.IMAGE_PNG;
            if (".jpeg".equals(extension) || ".jpg".equals(extension)) return MediaType.IMAGE_JPEG;
            if (".webp".equals(extension)) return MediaType.parseMediaType("image/webp");
        }
        return MediaType.APPLICATION_OCTET_STREAM;
    }

    private Medicion obtenerVisible(Long medicionId, Jwt jwt) {
        Medicion medicion = mediciones.findById(medicionId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Medición no encontrada"));
        if (!alcance.puedeAcceder(jwt, medicion.getPuntoId())) {
            throw new RecursoNoEncontradoException("Medición no encontrada");
        }
        return medicion;
    }

    private void validar(MultipartFile archivo) {
        if (archivo == null || archivo.isEmpty()) {
            throw new ConflictoOperacionException("Debe adjuntar una imagen");
        }
        if (archivo.getSize() > TAMANO_MAXIMO) {
            throw new ConflictoOperacionException("La imagen excede el tamaño máximo de 5 MB");
        }
        String extension = extension(archivo.getOriginalFilename());
        if (!EXTENSIONES_PERMITIDAS.contains(extension)) {
            throw new ConflictoOperacionException("Formato no permitido. Use JPG, PNG o WEBP");
        }
    }

    private Resource listarArchivos(Long medicionId) throws IOException {
        if (!Files.exists(directorio)) {
            throw new RecursoNoEncontradoException("Evidencia fotográfica no encontrada");
        }
        try (var archivos = Files.list(directorio)) {
            Path encontrado = archivos
                    .filter(path -> path.getFileName().toString().startsWith(medicionId + "-"))
                    .findFirst()
                    .orElseThrow(() ->
                            new RecursoNoEncontradoException("Evidencia fotográfica no encontrada"));
            return new UrlResource(encontrado.toUri());
        }
    }

    private void eliminarEvidenciasAnteriores(Long medicionId, Path evidenciaActual) throws IOException {
        String prefijo = medicionId + "-";
        try (var archivos = Files.list(directorio)) {
            for (Path archivo : archivos
                    .filter(path -> path.getFileName().toString().startsWith(prefijo))
                    .filter(path -> !path.equals(evidenciaActual))
                    .toList()) {
                Files.deleteIfExists(archivo);
            }
        }
    }

    private String extension(String nombre) {
        if (nombre == null) return "";
        int posicion = nombre.lastIndexOf('.');
        return posicion >= 0 ? nombre.substring(posicion).toLowerCase(Locale.ROOT) : "";
    }
}
