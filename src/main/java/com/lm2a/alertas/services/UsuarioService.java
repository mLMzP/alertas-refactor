package com.lm2a.alertas.services;

import com.lm2a.alertas.entities.Alerta;
import com.lm2a.alertas.entities.Usuario;
import com.lm2a.alertas.repositories.AlertaRepository;
import com.lm2a.alertas.repositories.UsuarioRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;


/**
 * Esta clase no es necesaria en la adaptacion a Ge-BACK porque no se gestionan los usuarios desde aqui.
 *
 */


@Service
public class UsuarioService {

        @Autowired
        private UsuarioRepository usuarioRepository;
        @Autowired
        private AlertaRepository alertaRepository;

        @Autowired
        private PasswordEncoder passwordEncoder; // Si usas Spring Security

        /**
         * Este metodo SI ES IMPORTANTE en Geº-BACK porque es el que calcula el hierachy path
         * deependiendo del del superior
         *
         * @param nuevoUsuario
         * @return
         */
        @Transactional
        public Usuario crearUsuario(Usuario nuevoUsuario) {
            // 1. Encriptar password
            nuevoUsuario.setPassword(passwordEncoder.encode(nuevoUsuario.getPassword()));

            // 2. Lógica de Jerarquía
            if (nuevoUsuario.getSuperior() != null && nuevoUsuario.getSuperior().getId() != null) {
                // Buscamos al superior en la DB para obtener su path actual
                Usuario superior = usuarioRepository.findById(nuevoUsuario.getSuperior().getId())
                        .orElseThrow(() -> new RuntimeException("Superior no encontrado"));

                // El nivel es el del superior + 1
                nuevoUsuario.setNivelJerarquico(superior.getNivelJerarquico() + 1);

                // Seteamos la entidad superior completa para la relación JPA
                nuevoUsuario.setSuperior(superior);
            } else {
                // Es un nodo raíz (Nivel A)
                nuevoUsuario.setNivelJerarquico(0);
                nuevoUsuario.setSuperior(null);
            }

            // 3. Guardamos primero para obtener el ID (si es IDENTITY)
            Usuario usuarioGuardado = usuarioRepository.save(nuevoUsuario);

            // 4. Construimos el path: "/id_superior/id_actual/"
            String path;
            if (usuarioGuardado.getSuperior() != null) {
                path = usuarioGuardado.getSuperior().getHierarchyPath() + usuarioGuardado.getId() + "/";
            } else {
                path = "/" + usuarioGuardado.getId() + "/";
            }

            usuarioGuardado.setHierarchyPath(path);

            // 5. Actualizamos con el path generado
            return usuarioRepository.save(usuarioGuardado);
        }


    @Transactional
    public Alerta traeAlerta() {
        List<Alerta> all = alertaRepository.findAll();
        Alerta alerta = all.get(0);
        return alerta;
    }
}
