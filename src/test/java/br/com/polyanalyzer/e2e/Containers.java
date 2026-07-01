package br.com.polyanalyzer.e2e;

import org.springframework.test.context.DynamicPropertyRegistry;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.rabbitmq.RabbitMQContainer;

@SuppressWarnings({"rawtypes","resource"})
public enum Containers {

    INSTANCE;

    static RabbitMQContainer rabbitMQContainer = new RabbitMQContainer("rabbitmq:4.2.0-management")
            .withAdminUser("polyanalyzer")
            .withAdminPassword("polyanalyzer");

    static MySQLContainer mysql = ((MySQLContainer) new MySQLContainer("mysql:8.4")
            .dependsOn(rabbitMQContainer))
            .withDatabaseName("polyanalyzer")
            .withUsername("polyanalyzer")
            .withPassword("polyanalyzer");

    static {
        rabbitMQContainer.start();
        mysql.start();
    }

    public void setup(DynamicPropertyRegistry registry){
        // Usa a porta mapeada aleatória do Testcontainers, evitando conflito com 3306
        // do docker-compose
        registry.add("spring.datasource.url",
                () -> String.format("jdbc:mysql://%s:%d/%s?useSSL=false&allowPublicKeyRetrieval=true",
                        mysql.getHost(), mysql.getFirstMappedPort(), mysql.getDatabaseName()));
        registry.add("spring.datasource.username", mysql::getUsername);
        registry.add("spring.datasource.password", mysql::getPassword);
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "validate");

        // Configurações do RabbitMQ
        registry.add("spring.rabbitmq.host", rabbitMQContainer::getHost);
        registry.add("spring.rabbitmq.port", rabbitMQContainer::getAmqpPort);
        registry.add("spring.rabbitmq.username", rabbitMQContainer::getAdminUsername);
        registry.add("spring.rabbitmq.password", rabbitMQContainer::getAdminPassword);
        
    }

}
