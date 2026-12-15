package cl.nutrivida.backend_nutrivida;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class BackendNutrividaApplication {

	public static void main(String[] args) {
		SpringApplication.run(BackendNutrividaApplication.class, args);
	}

}
