package com.lm2a.alertas.faker;


import com.lm2a.alertas.entities.ConfiguracionEscalamiento;
import com.lm2a.alertas.entities.enums.Rol;
import com.lm2a.alertas.repositories.ConfiguracionEscalamientoRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

@Configuration
@Profile("soloMiTarea")
public class ConfiguracionEscalamientoInit implements CommandLineRunner {

    @Autowired
    private ConfiguracionEscalamientoRepository configRepository;

    @Override
    public void run(String... args) {
        // Solo insertar si está vacía
        if (configRepository.count() == 0) {

            // Rol D
            ConfiguracionEscalamiento configD = new ConfiguracionEscalamiento();
            configD.setRolAplicable(Rol.D);
//            configD.setTiempoEscalamientoMinutos(60);
//            configD.setTiempoAlertaProximidadMinutos(30);
            configD.setActivo(true);
            configRepository.save(configD);

            // Rol C
            ConfiguracionEscalamiento configC = new ConfiguracionEscalamiento();
            configC.setRolAplicable(Rol.C);
//            configC.setTiempoEscalamientoMinutos(120);
//            configC.setTiempoAlertaProximidadMinutos(60);
            configC.setActivo(true);
            configRepository.save(configC);

            // Rol B
            ConfiguracionEscalamiento configB = new ConfiguracionEscalamiento();
            configB.setRolAplicable(Rol.B);
//            configB.setTiempoEscalamientoMinutos(240);
//            configB.setTiempoAlertaProximidadMinutos(120);
            configB.setActivo(true);
            configRepository.save(configB);

            // Rol A
            ConfiguracionEscalamiento configA = new ConfiguracionEscalamiento();
            configA.setRolAplicable(Rol.A);
//            configA.setTiempoEscalamientoMinutos(0);
//            configA.setTiempoAlertaProximidadMinutos(0);
            configA.setActivo(false);
            configRepository.save(configA);

            System.out.println("Configuraciones de escalamiento inicializadas");
        }
    }
}
