package ms.ensaj.client.Model;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Transient;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data

@Entity
@Builder
@AllArgsConstructor
public class Client {

    @Id
    @GeneratedValue
    private Long id;
    private String nom;

    private String keycloakUserId;
    private String email;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    private Boolean active;



    public Client() {
    }

    private Integer age;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public void setNom(String nom) {
        this.nom = nom;
    }

    public void setAge(Integer age) {
        this.age = age;
    }

    public String getNom() {
        return nom;
    }

    public Integer getAge() {
        return age;
    }


    public Client(Long id, String nom, Integer age) {
        this.id = id;
        this.nom = nom;
        this.age = age;
    }

}
