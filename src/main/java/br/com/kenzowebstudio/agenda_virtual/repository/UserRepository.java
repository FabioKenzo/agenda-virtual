package br.com.kenzowebstudio.agenda_virtual.repository;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import br.com.kenzowebstudio.agenda_virtual.model.User;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    @Query("""
            SELECT u
            FROM User u
            WHERE u.role = br.com.kenzowebstudio.agenda_virtual.model.Role.RESPONSAVEL
              AND u.ativo = true
            """)
    List<User> findAllActiveResponsaveis();

    @Query("""
            SELECT DISTINCT u
            FROM User u
            JOIN Student s ON s.user = u
            WHERE u.role = br.com.kenzowebstudio.agenda_virtual.model.Role.RESPONSAVEL
              AND u.ativo = true
              AND s.turma IN :turmas
            """)
    List<User> findActiveResponsaveisByTurmas(
            @Param("turmas") Set<String> turmas);
}
