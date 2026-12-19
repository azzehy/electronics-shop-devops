package ms.ensaj.catalogue.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Turns business errors into HTTP answers. 409 Conflict = "your request is valid,
 * but the current state (the stock) does not allow it".
 * Validation errors (@Valid) are already turned into 400 by Spring.
 */
@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(StockInsuffisantException.class)
    public ProblemDetail stockInsuffisant(StockInsuffisantException e) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, e.getMessage());
        problem.setTitle("Stock insuffisant");
        problem.setProperty("skuCodes", e.getSkuCodes());   // which products, so the UI can say it
        return problem;
    }

    @ExceptionHandler(ReservationDejaLibereeException.class)
    public ProblemDetail dejaLiberee(ReservationDejaLibereeException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, e.getMessage());
    }
}
