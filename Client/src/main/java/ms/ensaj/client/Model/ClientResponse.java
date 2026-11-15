package ms.ensaj.client.Model;


import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
public class ClientResponse {
    private Long id;
    private String nom;
    private Integer age;
    private List<Voiture> voitures;

    public ClientResponse() {
    }

    public ClientResponse(Long id, String nom, Integer age, List<Voiture> voitures) {
        this.id = id;
        this.nom = nom;
        this.age = age;
        this.voitures = voitures;
    }
}
