package ms.ensaj.client;

import ms.ensaj.client.Model.Client;
import ms.ensaj.client.Repository.ClientRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Bean;

@EnableFeignClients
@SpringBootApplication
public class ClientApplication {

	public static void main(String[] args) {
		SpringApplication.run(ClientApplication.class, args);
	}

	@Bean
	CommandLineRunner initialiserBaseH2(ClientRepository clientRepository) {
		return args->{
			clientRepository.save( new Client(null, "Chafik Baidada", Integer.parseInt("36")) );
			clientRepository.save( new Client(null, "Fattouhi Radwa", Integer.parseInt("23")) );
			clientRepository.save( new Client(null, "Elloubab Aya", Integer.parseInt("22")) );

		};
	}
	}
