package ms.ensaj.catalogue.exception;

/** A reservation that was released cannot be reserved again with the same order number. */
public class ReservationDejaLibereeException extends RuntimeException {

    public ReservationDejaLibereeException(String numCommande) {
        super("La réservation " + numCommande + " a déjà été libérée");
    }
}
