package org.example;

import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Cada hora manda los recordatorios y los pedidos de reseña. Solo funciona donde la variable de entorno
 * CORREOS_AUTOMATICOS vale "si" (el servidor de producción): así las computadoras del equipo y el sitio de
 * pruebas nunca les escriben a los clientes por su cuenta.
 */
@WebListener
public class CorreoAutomaticoListener implements ServletContextListener {

    private ScheduledExecutorService scheduler;

    @Override
    public void contextInitialized(ServletContextEvent sce) {

        String activar = System.getenv("CORREOS_AUTOMATICOS");

        if (activar == null || !activar.trim().equalsIgnoreCase("si")) {
            System.out.println("Correos automaticos desactivados (CORREOS_AUTOMATICOS no vale \"si\").");
            return;
        }

        scheduler = Executors.newSingleThreadScheduledExecutor();

        scheduler.scheduleAtFixedRate(() -> {
                    try {

                        CorreoAutomaticoServicio servicio = new CorreoAutomaticoServicio();

                        servicio.procesarCorreos();

                    } catch (Exception e) {

                        System.err.println("Error al procesar los correos automáticos");

                        e.printStackTrace();
                    }
                },

                10,
                3600,
                TimeUnit.SECONDS);

        System.out.println("Servicio de correos automaticos iniciado.");
    }

    @Override
    public void contextDestroyed(ServletContextEvent sce) {

        if (scheduler != null) {
            scheduler.shutdownNow();
        }

        System.out.println("Servicio de correos automáticos detenido.");
    }
}