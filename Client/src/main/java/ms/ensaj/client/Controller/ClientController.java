package ms.ensaj.client.Controller;

import ms.ensaj.client.Model.Client;
import ms.ensaj.client.Model.ClientResponse;
import ms.ensaj.client.Model.Voiture;
import ms.ensaj.client.Repository.ClientRepository;
import ms.ensaj.client.Service.ClientService;
import ms.ensaj.client.Service.VoitureClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
public class ClientController {

    @Autowired
    ClientRepository clientRepository;


    @Autowired
    private ClientService clientService;

    @Autowired
    private VoitureClient voitureClient ;
    
    @GetMapping("/clients")
    public List<Client> chercherClients(){
        List<Client> clients = clientRepository.findAll();
        return clients;
    }

    @GetMapping("/clients/{id}")
    public Client chercherUnClient(@PathVariable Long id) throws Exception{

        return clientRepository.findById(id).orElseThrow(()->new Exception("Client not found"));
    }

    @GetMapping("/clients/{id}/with-voitures")
    public ClientResponse getClientWithVoitures(@PathVariable Long id) {
        Client c = clientRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Client not found: " + id));

        List<Voiture> voitures = voitureClient.voituresByClient(id);
        return new ClientResponse(c.getId(), c.getNom(), c.getAge(), voitures);
    }


    // Afficher un client par ID
    @GetMapping("/client/{id}")
    public Client chercherClient(@PathVariable long id) throws Exception {
        Client client = clientRepository.findById(id).orElse(null);

        return client;
    }

    // Enregistrer un client
    @PostMapping("/client")
    public Client enregistrerClient(@RequestBody Client client) {
        return this.clientService.enregistrerClient(client).getBody();
    }

    // Modifier un client
    @PutMapping("/client/{id}")
    public ResponseEntity<Client> modifierClient(@PathVariable long id,
                                                 @RequestBody Client client) throws Exception {
        return this.clientService.modifierClient(id, client);
    }


    @DeleteMapping("/clients/{id}")
    public void delete(@PathVariable Long id){
        clientService.supprimerClient(id);
    }
}
