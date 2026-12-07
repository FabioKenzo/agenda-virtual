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
import java.time.LocalDate;
import java.util.Set;
import br.com.kenzowebstudio.agenda_virtual.model.Student;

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

        @Test
        void deveRetornarResponsavelUmaUnicaVezMesmoComDoisFilhosNaMesmaTurma() {

                // Arrange
                User responsavel = criarUsuario(
                                "Responsável com dois filhos",
                                "responsavel.doisfilhos@teste.com",
                                Role.RESPONSAVEL,
                                true);

                entityManager.persist(responsavel);

                Student aluno1 = Student.builder()
                                .nome("Aluno 1")
                                .dataNascimento(LocalDate.of(2023, 3, 10))
                                .turma("G1")
                                .user(responsavel)
                                .createdAt(LocalDateTime.now())
                                .build();

                Student aluno2 = Student.builder()
                                .nome("Aluno 2")
                                .dataNascimento(LocalDate.of(2023, 5, 15))
                                .turma("G1")
                                .user(responsavel)
                                .createdAt(LocalDateTime.now())
                                .build();

                entityManager.persist(aluno1);
                entityManager.persist(aluno2);

                entityManager.flush();
                entityManager.clear();

                // Act
                List<User> responsaveis = userRepository.findActiveResponsaveisByTurmas(Set.of("G1"));

                // Assert
                assertEquals(1, responsaveis.size());

                assertEquals(
                                responsavel.getId(),
                                responsaveis.get(0).getId());
        }

        @Test
        void deveBuscarSomenteResponsaveisDasTurmasSelecionadas() {

                // Arrange
                User responsavelG1 = criarUsuario(
                                "Responsável G1",
                                "responsavel.g1@teste.com",
                                Role.RESPONSAVEL,
                                true);

                User responsavelG2 = criarUsuario(
                                "Responsável G2",
                                "responsavel.g2@teste.com",
                                Role.RESPONSAVEL,
                                true);

                entityManager.persist(responsavelG1);
                entityManager.persist(responsavelG2);

                Student alunoG1 = Student.builder()
                                .nome("Aluno G1")
                                .dataNascimento(LocalDate.of(2023, 3, 10))
                                .turma("G1")
                                .user(responsavelG1)
                                .createdAt(LocalDateTime.now())
                                .build();

                Student alunoG2 = Student.builder()
                                .nome("Aluno G2")
                                .dataNascimento(LocalDate.of(2022, 3, 10))
                                .turma("G2")
                                .user(responsavelG2)
                                .createdAt(LocalDateTime.now())
                                .build();

                entityManager.persist(alunoG1);
                entityManager.persist(alunoG2);

                entityManager.flush();
                entityManager.clear();

                // Act
                List<User> responsaveis = userRepository.findActiveResponsaveisByTurmas(Set.of("G1"));

                // Assert
                assertEquals(1, responsaveis.size());
                assertEquals(responsavelG1.getId(), responsaveis.get(0).getId());
        }

        @Test
        void naoDeveBuscarResponsaveisInativosDaTurma() {

                // Arrange
                User responsavelAtivo = criarUsuario(
                                "Responsável Ativo",
                                "ativo.g1@teste.com",
                                Role.RESPONSAVEL,
                                true);

                User responsavelInativo = criarUsuario(
                                "Responsável Inativo",
                                "inativo.g1@teste.com",
                                Role.RESPONSAVEL,
                                false);

                entityManager.persist(responsavelAtivo);
                entityManager.persist(responsavelInativo);

                Student alunoAtivo = Student.builder()
                                .nome("Aluno Ativo")
                                .dataNascimento(LocalDate.of(2023, 3, 10))
                                .turma("G1")
                                .user(responsavelAtivo)
                                .createdAt(LocalDateTime.now())
                                .build();

                Student alunoInativo = Student.builder()
                                .nome("Aluno Inativo")
                                .dataNascimento(LocalDate.of(2023, 5, 15))
                                .turma("G1")
                                .user(responsavelInativo)
                                .createdAt(LocalDateTime.now())
                                .build();

                entityManager.persist(alunoAtivo);
                entityManager.persist(alunoInativo);

                entityManager.flush();
                entityManager.clear();

                // Act
                List<User> responsaveis = userRepository.findActiveResponsaveisByTurmas(Set.of("G1"));

                // Assert
                assertEquals(1, responsaveis.size());
                assertEquals(responsavelAtivo.getId(), responsaveis.get(0).getId());
        }

}
