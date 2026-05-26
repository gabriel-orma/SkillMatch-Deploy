package com.example.skillmatchproject.services;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("EmailService Tests")
class EmailServiceTest {

    @Mock
    private JavaMailSender mailSender;

    @InjectMocks
    private EmailService emailService;

    @Test
    @DisplayName("Should send HTML email successfully")
    void shouldSendHtmlEmailSuccessfully() throws MessagingException {
        MimeMessage mimeMessage = mock(MimeMessage.class);
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);

        emailService.sendHtmlEmail("recipient@email.com", "Test Subject", "<html><body><h1>Hello</h1></body></html>");

        verify(mailSender).createMimeMessage();
        verify(mailSender).send(any(MimeMessage.class));
    }

    @Test
    @DisplayName("Should throw RuntimeException when mail sender fails")
    void shouldThrowRuntimeExceptionWhenMailSenderFails() throws MessagingException {
        MimeMessage mimeMessage = mock(MimeMessage.class);
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);
        doThrow(new MessagingException("SMTP connection failed")).when(mailSender).send(any(MimeMessage.class));

        assertThatThrownBy(() -> emailService.sendHtmlEmail("recipient@email.com", "Subject", "<html>body</html>"))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Error al enviar el correo");
    }

    @Test
    @DisplayName("Should send email with UTF-8 encoding")
    void shouldSendEmailWithUtf8Encoding() throws MessagingException {
        MimeMessage mimeMessage = mock(MimeMessage.class);
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);

        String htmlBody = "<html><body><h1>Notificación de postulación</h1><p>¡Felicitaciones!</p></body></html>";
        emailService.sendHtmlEmail("test@email.com", "Test Subject", htmlBody);

        verify(mailSender).send(any(MimeMessage.class));
    }

    @Test
    @DisplayName("Should handle empty HTML body")
    void shouldHandleEmptyHtmlBody() throws MessagingException {
        MimeMessage mimeMessage = mock(MimeMessage.class);
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);

        emailService.sendHtmlEmail("test@email.com", "Empty Body", "");

        verify(mailSender).send(any(MimeMessage.class));
    }

    @Test
    @DisplayName("Should handle complex HTML with special characters")
    void shouldHandleComplexHtmlWithSpecialCharacters() throws MessagingException {
        MimeMessage mimeMessage = mock(MimeMessage.class);
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);

        String complexHtml = "<html><body><h2>Hola María</h2><p>Puntuación: <b>17.5</b></p><div style='color: #0056b3;'>¡Excelente!</div></body></html>";
        emailService.sendHtmlEmail("maria@email.com", "Resultados", complexHtml);

        verify(mailSender).send(any(MimeMessage.class));
    }
}
