package br.com.kenzowebstudio.agenda_virtual.repository;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.test.context.ActiveProfiles;
import br.com.kenzowebstudio.agenda_virtual.model.Role;
import br.com.kenzowebstudio.agenda_virtual.model.User;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.time.LocalDateTime;
import java.util.List;


@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class UserRepositoryIntegrationTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EntityManager entityManager;

    private User criarUsuario(
            String nome,
            String email,
            Role role,
            boolean ativo) {

        LocalDateTime now = LocalDateTime.now();

        return User.builder()
                .nome(nome)
                .email(email)
                .senha("senha-teste")
                .role(role)
                .ativo(ativo)
                .createdAt(now)
                .updatedAt(now)
                .build();
    }

    @Test
    void deveCarregarRepositorioComPostgreSQL() {

        assertNotNull(userRepository);
        assertNotNull(entityManager);
    }

    @Test
    void deveBuscarSomenteResponsaveisAtivos() {

        // Arrange
        User responsavel1 = criarUsuario(
                "Responsável 1",
                "responsavel1.integracao@teste.com",
                Role.RESPONSAVEL,
                true);

        User responsavel2 = criarUsuario(
                "Responsável 2",
                "responsavel2.integracao@teste.com",
                Role.RESPONSAVEL,
                true);

        User responsavelInativo = criarUsuario(
                "Responsável Inativo",
                "inativo.integracao@teste.com",
                Role.RESPONSAVEL,
                false);

        User administrador = criarUsuario(
                "Administrador",
                "admin.integracao@teste.com",
                Role.ADMIN,
                true);

        entityManager.persist(responsavel1);
        entityManager.persist(responsavel2);
        entityManager.persist(responsavelInativo);
        entityManager.persist(administrador);

        entityManager.flush();
        entityManager.clear();

        // Act
        List<User> responsaveis = userRepository.findAllActiveResponsaveis();

        // Assert
        assertEquals(2, responsaveis.size());

        assertTrue(responsaveis.stream()
                .allMatch(user -> user.getRole() == Role.RESPONSAVEL));

        assertTrue(responsaveis.stream()
                .allMatch(user -> Boolean.TRUE.equals(user.getAtivo())));
    }

}
