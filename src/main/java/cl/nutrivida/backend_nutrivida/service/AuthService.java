package cl.nutrivida.backend_nutrivida.service;

import cl.nutrivida.backend_nutrivida.dto.Contratos.Credenciales;
import cl.nutrivida.backend_nutrivida.dto.Contratos.Perfil;
import cl.nutrivida.backend_nutrivida.dto.Contratos.Sesion;
import cl.nutrivida.backend_nutrivida.model.Usuario;
import cl.nutrivida.backend_nutrivida.repository.UsuarioRepository;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.nio.charset.StandardCharsets;

@Service
public class AuthService {

    @Autowired
    private UsuarioRepository repo;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtEncoder jwtEncoder;

    public ResponseEntity<?> login(Credenciales datos) {
        String correo = datos.correo().trim().toLowerCase(Locale.ROOT);
        String contrasena = datos.contrasena();
        if (contrasena.getBytes(StandardCharsets.UTF_8).length > 72) {
            return ResponseEntity.status(401).body("Credenciales incorrectas");
        }

        Usuario usuario = repo.findByCorreo(correo).orElse(null);

        if (usuario == null) {
            return ResponseEntity.status(401)
                    .body("Credenciales incorrectas");
        }

        if (!Character.valueOf('S').equals(usuario.getActivo())
                || !usuario.tieneRolValido()
                || !passwordEncoder.matches(
                    contrasena, usuario.getContrasenaHash()
                )) {
            return ResponseEntity.status(401)
                    .body("Credenciales incorrectas");
        }

        Instant ahora = Instant.now();

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("nutrivida")
                .subject(usuario.getIdUsuario().toString())
                .issuedAt(ahora)
                .expiresAt(ahora.plusSeconds(1800))
                .claim("roles", List.of(usuario.getRol()))
                .build();

        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();

        String token = jwtEncoder.encode(
                JwtEncoderParameters.from(header, claims)
        ).getTokenValue();

        return ResponseEntity.ok(
                new Sesion(token, "Bearer", Perfil.de(usuario))
        );
    }
}
