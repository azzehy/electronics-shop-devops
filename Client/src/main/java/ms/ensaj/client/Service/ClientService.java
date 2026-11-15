package ms.ensaj.client.Service;

import ms.ensaj.client.Kafka.ClientDeletedEvent;
import ms.ensaj.client.Model.Client;
import ms.ensaj.client.Repository.ClientRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ClientService {

    @Autowired
    private ClientRepository clientRepository;

    @Autowired
    private KafkaTemplate<String, ClientDeletedEvent> kafkaTemplate;

    private static final String TOPIC = "client.deleted.v1";

    // Afficher les clients
    public List<Client> retournerListeClients() {
        return clientRepository.findAll();
    }

    // Afficher un client (par id)
    public Client retournerClient(Long id) throws Exception {
        return clientRepository.findById(id)
                .orElseThrow(() -> new Exception("Client n'existe pas"));
    }

    // Enregistrer un client
    public ResponseEntity<Client> enregistrerClient(Client client) {
        Client savedClient = clientRepository.save(client);
        return ResponseEntity.ok(savedClient);
    }

    // Modifier un client
    public ResponseEntity<Client> modifierClient(Long id, Client client) throws Exception {
        Client existing = clientRepository.findById(id)
                .orElseThrow(() -> new Exception("Client n'existe pas"));
        client.setId(existing.getId());
        clientRepository.save(client);
        return ResponseEntity.ok(client);
    }

    // Supprimer un client
    @Transactional
    public void supprimerClient(Long clientId) {
        // domain
        clientRepository.deleteById(clientId);

        // event
        var event = ClientDeletedEvent.of(clientId);
        kafkaTemplate.send(TOPIC, event.getEventId(), event);
    }
}