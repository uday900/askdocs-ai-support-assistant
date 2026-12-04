package com.darla.askdocs;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
		"spring.datasource.url=jdbc:postgresql://localhost:1/askdocs_test",
		"spring.datasource.username=test",
		"spring.datasource.password=test",
		"spring.jpa.hibernate.ddl-auto=none",
		"spring.jpa.database-platform=org.hibernate.dialect.PostgreSQLDialect",
		"spring.flyway.enabled=false",
		"spring.ai.vectorstore.pgvector.initialize-schema=false",
		"jwt.secret-key=0123456789abcdef0123456789abcdef",
		"jwt.expiration=7200000",
		"askdocs.storage.path=./storage",
		"GEMINI_API_KEY=test",
		"spring.ai.google.genai.api-key=test"
})
class AskdocsApplicationTests {

	@Test
	void contextLoads() {
	}

}
