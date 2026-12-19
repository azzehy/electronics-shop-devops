package ms.ensaj.commande.exception;

import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Honest HTTP answers. Before, every failure became "201 Created" with an error sentence in the
 * body, so the frontend emptied the cart and said "order sent".
 *   409 = the order is valid but the stock does not allow it (the user can change the cart)
 *   503 = Catalogue is down or the circuit breaker is open (the user can retry later)
 *   400 = invalid input (handled by Spring for @Valid)
 */
@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(StockInsuffisantException.class)
    public ProblemDetail stockInsuffisant(StockInsuffisantException e) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, e.getMessage());
        problem.setTitle("Stock insuffisant");
        problem.setProperty("skuCodes", e.getSkuCodes());
        return problem;
    }

    @ExceptionHandler({CatalogueIndisponibleException.class, CallNotPermittedException.class})
    public ProblemDetail catalogueIndisponible() {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE,
                "Impossible de vérifier le stock pour le moment. Votre commande n'a pas été passée.");
        problem.setTitle("Service catalogue indisponible");
        return problem;
    }
}
