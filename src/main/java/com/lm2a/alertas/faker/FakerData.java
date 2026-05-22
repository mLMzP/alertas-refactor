package com.lm2a.alertas.faker;

import com.lm2a.alertas.dtos.requests.UsuarioRequestDTO;
import com.lm2a.alertas.entities.Usuario;
import com.lm2a.alertas.entities.enums.Rol;
import com.lm2a.alertas.services.UsuarioService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.Random;

@Slf4j
@Component
public class FakerData { //implements CommandLineRunner {

    @Autowired
    UsuarioService usuarioService;

    String[] nombres = {"Adriana", "Beatriz", "Carlota", "Daniel", "Ernesto", "Federico", "Guillermo", "Horacio", "Ines", "Javier", "Karl", "Linda", "Mario", "Nene", "Osvaldo", "Pablo", "Quetzal", "Ramiro", "Silvia"};
    String[] apellidos = {"Areces", "Belmondo", "Caceres", "Danubio", "Esquivel", "Fraga", "Gonzalez", "Homero", "Idurriaga", "Jasper", "Klein", "LaMenza", "Marini", "Nunez", "OBrien", "Picasso", "Quinones", "Rodriguez", "Suarez"};

    int x;

    public void run(String... args) throws Exception {
        System.out.println("¡Aplicación lista! Ejecutando lógica inicial...");

        int x = 1;
        //log.info("-------- A -----------");
        //generarUsuarioCero();
        log.info("-------- Bs -----------");
        getNUsersRolB(10);
        log.info("-------- Cs -----------");
        getNUsersRolC(20);
        log.info("-------- Ds -----------");
        getNUsersRolD(60);
    }




    public int generateNivelJerarquico() {
        int min = 1;
        int max = 10;
        return (int) (Math.random() * (max - min + 1) + min);
    }


    public String generateNombre() {
        return nombres[(int) (Math.random() * nombres.length)];
    }

    public String generateApellido() {
        return apellidos[(int) (Math.random() * apellidos.length)];
    }

    public String generateEmail() {
        return generateNombre() + "." + generateApellido() + "@gmail.com";
    }
    public String generateNombreUsuario() {
        return generateNombre() +" "+ generateApellido();
    }
    public String generatePassword() {
        return generateApellido()+generateNombre()+"!";
    }

    public String obtenerRolAzar() {
        String opciones = "BCDE";
        Random random = new Random();

        // Genera un índice entre 0 y 3
        int indice = random.nextInt(opciones.length());

        return String.valueOf(opciones.charAt(indice));
    }

    public void generarUsuarioCero(){
        ++x;
        String nombre = generateNombre();
        String apellido = generateApellido();
        String nombreUsuario = nombre+" "+apellido;
        String email = nombre + "." + apellido + "@gmail.com";
        Rol rol = Rol.A;
        String password = getPassword(nombre, apellido);

        UsuarioRequestDTO newUserDto = new UsuarioRequestDTO();
        newUserDto.setNombre(nombreUsuario);
        newUserDto.setEmail(email);
        newUserDto.setRol(rol);
        newUserDto.setSuperiorId(0L);
        newUserDto.setPassword(password);

        log.info(x + " - "+ newUserDto.toString());
        persistirUsuario(newUserDto);
    }

    private String getPassword(String nombre, String apellido) {
        return "@"+nombre+apellido+"!";
    }

    public void getNUsersRolB(int n){
        for(int i=0; i<n; ++i){
            ++x;
            String nombre = generateNombre();
            String apellido = generateApellido();
            String nombreUsuario = nombre+" "+apellido;
            String email = nombre + "." + apellido + "@gmail.com";
            Rol rol = Rol.B;

            UsuarioRequestDTO newUserDto = new UsuarioRequestDTO();
            newUserDto.setNombre(nombreUsuario);
            newUserDto.setEmail(email);
            newUserDto.setRol(rol);
            newUserDto.setSuperiorId(1L);
            newUserDto.setPassword(getPassword(nombre, apellido));
            log.info(x + " - "+ newUserDto.toString());
            persistirUsuario(newUserDto);
        }
    }

    public long generateSuperior(int min, int max) {
        return (int) (Math.random() * (max - min + 1) + min);
    }

    public void getNUsersRolC(int n){
        for(int i=0; i<n; ++i){
            ++x;
            String nombre = generateNombre();
            String apellido = generateApellido();
            String nombreUsuario = nombre+" "+apellido;
            String email = nombre + "." + apellido + "@gmail.com";
            Rol rol = Rol.C;

            UsuarioRequestDTO newUserDto = new UsuarioRequestDTO();
            newUserDto.setNombre(nombreUsuario);
            newUserDto.setEmail(email);
            newUserDto.setRol(rol);
            newUserDto.setSuperiorId(generateSuperior(2, 11));
            newUserDto.setPassword(getPassword(nombre, apellido));
            log.info(x + " - "+ newUserDto.toString());
            persistirUsuario(newUserDto);
        }
    }

    private void getNUsersRolD(int n) {
        for(int i=0; i<n; ++i){
            ++x;
            String nombre = generateNombre();
            String apellido = generateApellido();
            String nombreUsuario = nombre+" "+apellido;
            String email = nombre + "." + apellido + "@gmail.com";
            Rol rol = Rol.D;

            UsuarioRequestDTO newUserDto = new UsuarioRequestDTO();
            newUserDto.setNombre(nombreUsuario);
            newUserDto.setEmail(email);
            newUserDto.setRol(rol);
            newUserDto.setSuperiorId(generateSuperior(12, 31));
            newUserDto.setPassword(getPassword(nombre, apellido));
            log.info(x + " - "+ newUserDto.toString());
            persistirUsuario(newUserDto);
        }
    }

    public void persistirUsuario(UsuarioRequestDTO usuarioRequestDTO){
        Usuario nuevoUsuario = toEntity(usuarioRequestDTO);
        usuarioService.crearUsuario(nuevoUsuario);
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
