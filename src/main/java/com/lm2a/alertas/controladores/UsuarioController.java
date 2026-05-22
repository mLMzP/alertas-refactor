package com.lm2a.alertas.controladores;


import com.lm2a.alertas.dtos.requests.UsuarioRequestDTO;
import com.lm2a.alertas.entities.Alerta;
import com.lm2a.alertas.entities.Usuario;
import com.lm2a.alertas.repositories.AlertaRepository;
import com.lm2a.alertas.services.CustomUserDetailsService;
import com.lm2a.alertas.services.JwtService;
import com.lm2a.alertas.services.NotificacionService;
import com.lm2a.alertas.services.UsuarioService;
import io.swagger.v3.oas.annotations.Operation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@Slf4j
public class UsuarioController {

    @Autowired
    UsuarioService userService;
    @Autowired
    CustomUserDetailsService customUserDetailsService;
    @Autowired
    JwtService jwtService;
    @Autowired
    NotificacionService notificacionService;


    @Operation(summary = "(SOLO P/TEST: Permite obtener el JWT de un usuario)", description = "Permite obtener el JWT de un usuario por su email")
    @GetMapping("/jwt/{email}")
    public String prueba(@PathVariable String email) {
        UserDetails userDetails = customUserDetailsService.loadUserByUsername(email);
        return jwtService.generateToken(userDetails);
    }

    @Operation(summary = "(SOLO P/TEST: Permite dar de alta a un usuario)", description = "Permite agregar un usuario a la BBDD")
    @PostMapping("/user")
    public Usuario alta(@RequestBody UsuarioRequestDTO usuarioRequestDTO){
        Usuario nuevoUsuario = toEntity(usuarioRequestDTO);
        return userService.crearUsuario(nuevoUsuario);
    }

    @Operation(summary = "(SOLO P/TEST: Permite enviar una alerta)", description = "Permite probar el sitema de Alertas")
    @GetMapping("/nota")
    public ResponseEntity<String> enviar() {
        Alerta alerta = userService.traeAlerta();
        notificacionService.enviarNotificacion(alerta);
        return ResponseEntity.ok("Alerta enviada");
    }

    public Usuario toEntity(UsuarioRequestDTO dto) {
        if (dto == null) return null;

        Usuario usuario = new Usuario();

        // Mapeo de campos simples
        usuario.setNombre(dto.getNombre());
        usuario.setEmail(dto.getEmail());
        usuario.setRol(dto.getRol());
        usuario.setPassword(dto.getPassword()); // Recuerda encriptar después

        // Manejo de la relación jerárquica
        if (dto.getSuperiorId() != null) {
            Usuario superior = new Usuario();
            superior.setId(dto.getSuperiorId());
            usuario.setSuperior(superior);
        }

        return usuario;
    }

}
