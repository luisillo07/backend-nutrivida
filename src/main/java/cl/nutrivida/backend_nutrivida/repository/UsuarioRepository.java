package cl.nutrivida.backend_nutrivida.repository;

import cl.nutrivida.backend_nutrivida.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long>{
    
    Optional<Usuario> findByCorreo(String correo);
    boolean existsByCorreo(String correo);

}
