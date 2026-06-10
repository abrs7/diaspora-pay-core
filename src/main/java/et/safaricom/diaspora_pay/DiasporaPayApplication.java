package et.safaricom.diaspora_pay;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class DiasporaPayApplication {

	public static void main(String[] args) {
		SpringApplication.run(DiasporaPayApplication.class, args);
	}

}
