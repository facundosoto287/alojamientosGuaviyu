package org.example;

import jakarta.mail.Authenticator;
import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import jakarta.mail.PasswordAuthentication;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import jakarta.activation.DataHandler;
import jakarta.activation.DataSource;
import jakarta.mail.internet.MimeBodyPart;
import jakarta.mail.internet.MimeMultipart;
import jakarta.mail.util.ByteArrayDataSource;

import java.io.InputStream;

import java.util.List;
import java.util.Locale;
import java.util.Properties;

/**
 * Envío de correos por SMTP. Todo se configura con variables de entorno, así se puede cambiar de proveedor
 * sin tocar el código:
 * <ul>
 *   <li>MAIL_USUARIO y MAIL_PASSWORD: acceso al servidor de correo (obligatorias).</li>
 *   <li>MAIL_HOST y MAIL_PORT: el servidor. Si no están, se usa Gmail (smtp.gmail.com, 587).</li>
 *   <li>MAIL_REMITENTE: la dirección que ve quien recibe. Si no está, se usa MAIL_USUARIO.</li>
 *   <li>MAIL_RESPONDER_A: a dónde llegan las respuestas (opcional).</li>
 * </ul>
 */
public class CorreoServicio {

    private static final String NOMBRE_REMITENTE = "Alojamientos Guaviyú";

    /** Terminaciones de dominios que no existen en internet: los correos a esas direcciones siempre rebotan. */
    private static final List<String> TERMINACIONES_DE_PRUEBA =
            List.of(".test", ".invalid", ".example", ".localhost", "@example.com", "@example.org", "@example.net");

    private final String usuario;
    private final String contrasena;
    private final String servidor;
    private final String puerto;
    private final String remitente;
    private final String responderA;

    public CorreoServicio() {

        this.usuario = System.getenv("MAIL_USUARIO");
        this.contrasena = System.getenv("MAIL_PASSWORD");

        if (usuario == null || usuario.isBlank() || contrasena == null || contrasena.isBlank()) {

            throw new IllegalStateException("Faltan MAIL_USUARIO o MAIL_PASSWORD");
        }

        this.servidor = entorno("MAIL_HOST", "smtp.gmail.com");
        this.puerto = entorno("MAIL_PORT", "587");
        this.remitente = entorno("MAIL_REMITENTE", usuario);
        this.responderA = entorno("MAIL_RESPONDER_A", null);
    }

    private static String entorno(String nombre, String porDefecto) {
        String valor = System.getenv(nombre);
        return (valor == null || valor.isBlank()) ? porDefecto : valor.trim();
    }

    /** true si la dirección es inventada para pruebas (por ejemplo cliente001@prueba.test). */
    public static boolean esDireccionDePrueba(String direccion) {
        if (direccion == null) {
            return false;
        }
        String limpia = direccion.trim().toLowerCase(Locale.ROOT);
        return TERMINACIONES_DE_PRUEBA.stream().anyMatch(limpia::endsWith);
    }

    public void enviar(String destinatario, String asunto, String contenidoHtml) throws Exception {

        if (esDireccionDePrueba(destinatario)) {
            System.out.println("No se envió el correo \"" + asunto + "\": el destinatario es una dirección de prueba.");
            return;
        }

        Properties propiedades = new Properties();

        propiedades.put("mail.smtp.auth", "true");
        propiedades.put("mail.smtp.host", servidor);
        propiedades.put("mail.smtp.port", puerto);

        if (puerto.equals("465")) {
            propiedades.put("mail.smtp.ssl.enable", "true");
        } else if (!Boolean.getBoolean("correo.pruebas.sinTls")) { // solo las pruebas usan un servidor sin cifrado
            // La contraseña nunca viaja sin cifrar: si el servidor no ofrece STARTTLS, no se envía
            propiedades.put("mail.smtp.starttls.enable", "true");
            propiedades.put("mail.smtp.starttls.required", "true");
        }

        // Sin límite de tiempo, un servidor caído dejaría colgada la página que está enviando el correo
        propiedades.put("mail.smtp.connectiontimeout", "15000");
        propiedades.put("mail.smtp.timeout", "20000");
        propiedades.put("mail.smtp.writetimeout", "20000");

        Session sesion = Session.getInstance(
                propiedades,
                new Authenticator() {
                    @Override
                    protected PasswordAuthentication getPasswordAuthentication() {
                        return new PasswordAuthentication(usuario, contrasena);
                    }
                }
        );

        MimeMessage mensaje = new MimeMessage(sesion);

        mensaje.setFrom(new InternetAddress(remitente, NOMBRE_REMITENTE, "UTF-8"));

        if (responderA != null) {
            mensaje.setReplyTo(InternetAddress.parse(responderA));
        }

        mensaje.setRecipients(Message.RecipientType.TO, InternetAddress.parse(destinatario));

        mensaje.setSubject(asunto, "UTF-8");


        MimeMultipart contenidoCompleto = new MimeMultipart("related");


        // Parte HTML del correo
        MimeBodyPart parteHtml = new MimeBodyPart();

        parteHtml.setContent(contenidoHtml, "text/html; charset=UTF-8");

        contenidoCompleto.addBodyPart(parteHtml);


        // Logo incrustado
        agregarImagenInline(contenidoCompleto, "/logoAlojamientosGuaviyu.png", "logoGuaviyu");

        mensaje.setContent(contenidoCompleto);
        Transport.send(mensaje);
    }


    private void agregarImagenInline(MimeMultipart contenidoCompleto, String recurso, String cid) throws Exception {
        MimeBodyPart parteImagen = new MimeBodyPart();

        try (InputStream imagen = CorreoServicio.class.getResourceAsStream(recurso)) {

            if (imagen == null) {throw new IllegalStateException("No se encontró el recurso: " + recurso);}

            byte[] bytesImagen = imagen.readAllBytes();

            DataSource dataSource = new ByteArrayDataSource(bytesImagen, "image/png");

            parteImagen.setDataHandler(new DataHandler(dataSource));

            // Identificador usado desde el HTML: cid:iconoReserva.
            parteImagen.setContentID("<" + cid + ">");

            // Indica que forma parte visual del correo
            parteImagen.setDisposition(MimeBodyPart.INLINE);

            // Nombre de archivo para mejorar compatibilidad
            parteImagen.setFileName(cid + ".png");

            contenidoCompleto.addBodyPart(parteImagen);
        }
    }
}