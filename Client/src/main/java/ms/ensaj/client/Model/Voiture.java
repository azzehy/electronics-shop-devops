package ms.ensaj.client.Model;

import lombok.Data;

@Data
public class Voiture {
    private Long id;
    private String matricule;
    private String marque;
    private String model;

    public Voiture() {
    }

    public Voiture(Long id, String matricule, String marque, String model, Long idClient) {
        this.id = id;
        this.matricule = matricule;
        this.marque = marque;
        this.model = model;
        this.idClient = idClient;
    }

    private Long idClient;

    public String getMatricule() {
        return matricule;
    }

    public String getMarque() {
        return marque;
    }

    public String getModel() {
        return model;
    }

    public Long getIdClient() {
        return idClient;
    }

    public void setMatricule(String matricule) {
        this.matricule = matricule;
    }

    public void setMarque(String marque) {
        this.marque = marque;
    }

    public void setModel(String model) {
        this.model = model;
    }

    public void setIdClient(Long idClient) {
        this.idClient = idClient;
    }
}

