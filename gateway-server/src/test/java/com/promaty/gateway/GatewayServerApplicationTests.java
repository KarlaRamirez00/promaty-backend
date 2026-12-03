package com.promaty.gateway;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import com.promaty.gateway.support.TestJwt;

@SpringBootTest(properties = {
	"server.port=0",
	"eureka.client.enabled=false",
	"eureka.client.service-url.defaultZone=http://localhost:8761/eureka/",
	"jwt.secret=" + TestJwt.SECRET,
	"internal-api.secret=" + GatewayServerApplicationTests.INTERNAL_SECRET
})
class GatewayServerApplicationTests {

	static final String INTERNAL_SECRET = "secreto-interno-de-pruebas";

	@Test
	void contextLoads() {
	}

}
