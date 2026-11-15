package ms.ensaj.notificationservice.service;

import lombok.extern.slf4j.Slf4j;
import ms.ensaj.notificationservice.kafka.CommandeEtablieEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.mail.javamail.MimeMessagePreparator;
import org.springframework.stereotype.Service;

@Service
public class NotificationService {

    private final JavaMailSender javaMailSender;
    private static final Logger log =
            LoggerFactory.getLogger(NotificationService.class);

    public NotificationService(JavaMailSender javaMailSender) {
        this.javaMailSender = javaMailSender;
    }

    @KafkaListener(topics = "commande_etablie")
    public void listen(CommandeEtablieEvent event) {

        log.info("Message reçu depuis Kafka : {}", event);

        MimeMessagePreparator message = mimeMessage -> {
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage);
            helper.setFrom("shop@email.com");
            helper.setTo(event.getEmail());
            helper.setSubject("Commande confirmée : " + event.getNumCommande());
            helper.setText("""
                Bonjour %s %s,

                Votre commande numéro %s a été établie avec succès.

                Cordialement.
                """.formatted(
                    event.getPrenom(),
                    event.getNom(),
                    event.getNumCommande()
            ));
        };

        javaMailSender.send(message);
        log.info("Email envoyé !");
    }
}

