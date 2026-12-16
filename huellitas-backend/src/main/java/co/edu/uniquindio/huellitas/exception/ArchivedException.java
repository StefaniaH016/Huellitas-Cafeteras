package co.edu.uniquindio.huellitas.exception;

/**
 * M5.2: Excepción lanzada cuando se intenta operar sobre un caso archivado/resuelto
 * Se mapea a HTTP 409 Conflict en GlobalExceptionHandler
 */
public class ArchivedException extends RuntimeException {
    public ArchivedException(String message) {
        super(message);
    }

    public ArchivedException(String message, Throwable cause) {
        super(message, cause);
    }
}
