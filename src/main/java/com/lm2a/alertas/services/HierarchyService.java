package com.lm2a.alertas.services;


import com.lm2a.alertas.entities.Usuario;
import com.lm2a.alertas.entities.enums.Rol;
import com.lm2a.alertas.repositories.UsuarioRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Service
@Slf4j
public class HierarchyService {
    
    @Autowired
    private UsuarioRepository usuarioRepository;
    
    /**
     * Obtiene todos los subordinados (directos e indirectos) de un usuario
     */
    @Cacheable(value = "subordinados", key = "#usuarioId")
    public Set<Long> getSubordinadosIds(Long usuarioId) {
        Usuario usuario = usuarioRepository.findById(usuarioId)
            .orElseThrow(() -> new EntityNotFoundException("Usuario no encontrado"));
        
        // Rol A puede ver todo
        if (usuario.getRol() == Rol.A) {
            return usuarioRepository.findAllIds();
        }
        
        // Usando hierarchyPath para búsqueda eficiente
        String pathPattern = usuario.getHierarchyPath() + "%";
        Set<Long> subordinados = usuarioRepository.findIdsByHierarchyPathStartingWith(pathPattern);
        subordinados.add(usuarioId); // Incluirse a sí mismo
        
        return subordinados;
    }
    
    /**
     * Obtiene el superior inmediato de un usuario
     */
    public Optional<Usuario> getSuperiorInmediato(Long usuarioId) {
        return usuarioRepository.findById(usuarioId)
            .map(Usuario::getSuperior);
    }
    
    /**
     * Obtiene la cadena completa de superiores hasta el rol A
     */
    public List<Usuario> getCadenaDeSuperiores(Long usuarioId) {
        List<Usuario> cadena = new ArrayList<>();
        Optional<Usuario> actual = usuarioRepository.findById(usuarioId);
        
        while (actual.isPresent() && actual.get().getSuperior() != null) {
            Usuario superior = actual.get().getSuperior();
            cadena.add(superior);
            actual = Optional.of(superior);
        }
        
        return cadena;
    }
    
    /**
     * Obtiene el siguiente nivel en la jerarquía para escalamiento
     */
    public Optional<Usuario> getSiguienteNivelEscalamiento(Long usuarioId) {
        return getSuperiorInmediato(usuarioId);
    }
    
    /**
     * Verifica si un usuario puede ver los datos de otro
     */
    public boolean puedeVerDatosDeUsuario(Long supervisorId, Long subordinadoId) {
        if (supervisorId.equals(subordinadoId)) {
            return true;
        }
        
        Set<Long> subordinados = getSubordinadosIds(supervisorId);
        return subordinados.contains(subordinadoId);
    }
    
    /**
     * Actualiza el hierarchyPath cuando cambia la estructura
     */
    @Transactional
    @CacheEvict(value = "subordinados", allEntries = true)
    public void actualizarHierarchyPath(Long usuarioId) {
        Usuario usuario = usuarioRepository.findById(usuarioId)
            .orElseThrow(() -> new EntityNotFoundException("Usuario no encontrado"));
        
        String nuevoPath = construirHierarchyPath(usuario);
        usuario.setHierarchyPath(nuevoPath);
        usuarioRepository.save(usuario);
        
        // Actualizar recursivamente todos los subordinados
        List<Usuario> subordinadosDirectos = usuarioRepository.findBySuperiorId(usuarioId);
        for (Usuario subordinado : subordinadosDirectos) {
            actualizarHierarchyPath(subordinado.getId());
        }
    }
    
    private String construirHierarchyPath(Usuario usuario) {
        if (usuario.getSuperior() == null) {
            return "/" + usuario.getId() + "/";
        }
        
        String pathSuperior = usuario.getSuperior().getHierarchyPath();
        if (pathSuperior == null) {
            pathSuperior = construirHierarchyPath(usuario.getSuperior());
        }
        
        return pathSuperior + usuario.getId() + "/";
    }
}