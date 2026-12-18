package Models;

/**
 * Error de regla de negocio (p. ej. stock insuficiente) que debe mostrarse
 * tal cual al usuario.
 */
public class BusinessException extends Exception {

    public BusinessException(String message) {
        super(message);
    }
}
