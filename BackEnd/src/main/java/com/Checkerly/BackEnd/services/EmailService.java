package com.Checkerly.BackEnd.services;

import com.Checkerly.BackEnd.dto.EmailDTO;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;

@Service
public class EmailService {

    /**
     * Imagem de fundo do certificado, em src/main/resources.
     * Se o arquivo não existir, é gerado um certificado simples com o nome do participante e do evento.
     */
    private static final String BACKGROUND_IMAGE = "certificado.jpg";

    @Autowired
    private JavaMailSender javaMailSender;

    public void sendEmail(EmailDTO emailDTO, String name, String eventName) {
        String participantName = (name != null && !name.isBlank()) ? name : "Participante";
        String event = (eventName != null && !eventName.isBlank()) ? eventName : "Evento";

        try {
            // O PDF é gerado em memória: nada é gravado em disco e requisições simultâneas não se misturam
            byte[] certificate = createPdf(participantName, event);
            sendEmailWithAttachment(emailDTO.email(), "Certificado de Comparecimento", certificate, participantName, event);
        } catch (IOException | MessagingException e) {
            e.printStackTrace();
        }
    }

    private byte[] createPdf(String name, String eventName) throws IOException {
        try (PDDocument document = new PDDocument();
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {

            // Página A4 em paisagem
            PDPage page = new PDPage(new PDRectangle(PDRectangle.A4.getHeight(), PDRectangle.A4.getWidth()));
            document.addPage(page);

            float pageWidth = page.getMediaBox().getWidth();
            float pageHeight = page.getMediaBox().getHeight();

            ClassPathResource background = new ClassPathResource(BACKGROUND_IMAGE);

            try (PDPageContentStream content = new PDPageContentStream(document, page)) {
                if (background.exists()) {
                    drawBackground(document, content, background, pageWidth, pageHeight);
                } else {
                    drawDefaultCertificate(content, pageWidth, pageHeight, name, eventName);
                }
            }

            document.save(output);
            return output.toByteArray();
        }
    }

    private void drawBackground(PDDocument document, PDPageContentStream content, ClassPathResource background,
                                float pageWidth, float pageHeight) throws IOException {
        byte[] imageBytes;
        try (InputStream input = background.getInputStream()) {
            imageBytes = input.readAllBytes();
        }

        PDImageXObject image = PDImageXObject.createFromByteArray(document, imageBytes, BACKGROUND_IMAGE);

        // Ajusta a imagem ao tamanho da página, mantendo as proporções, e centraliza
        float scale = Math.min(pageWidth / image.getWidth(), pageHeight / image.getHeight());
        float scaledWidth = image.getWidth() * scale;
        float scaledHeight = image.getHeight() * scale;
        float x = (pageWidth - scaledWidth) / 2;
        float y = (pageHeight - scaledHeight) / 2;

        content.drawImage(image, x, y, scaledWidth, scaledHeight);
    }

    private void drawDefaultCertificate(PDPageContentStream content, float pageWidth, float pageHeight,
                                        String name, String eventName) throws IOException {
        PDFont bold = PDType1Font.HELVETICA_BOLD;
        PDFont regular = PDType1Font.HELVETICA;

        // Moldura
        content.setLineWidth(2f);
        content.addRect(36, 36, pageWidth - 72, pageHeight - 72);
        content.stroke();

        drawCentered(content, bold, 30, "CERTIFICADO DE COMPARECIMENTO", pageWidth, pageHeight - 150);
        drawCentered(content, regular, 16, "Certificamos que", pageWidth, pageHeight - 220);
        drawCentered(content, bold, 26, name, pageWidth, pageHeight - 265);
        drawCentered(content, regular, 16, "participou do evento", pageWidth, pageHeight - 310);
        drawCentered(content, bold, 20, eventName, pageWidth, pageHeight - 350);
    }

    private void drawCentered(PDPageContentStream content, PDFont font, float size, String text,
                              float pageWidth, float y) throws IOException {
        String safeText = encodable(font, text);
        float textWidth = font.getStringWidth(safeText) / 1000 * size;

        content.beginText();
        content.setFont(font, size);
        content.newLineAtOffset((pageWidth - textWidth) / 2, y);
        content.showText(safeText);
        content.endText();
    }

    /**
     * As fontes padrão do PDF aceitam acentos do português, mas não qualquer caractere.
     * Se o texto tiver algum caractere não suportado, remove os acentos e mantém só ASCII.
     */
    private String encodable(PDFont font, String text) throws IOException {
        try {
            font.encode(text);
            return text;
        } catch (IllegalArgumentException e) {
            String withoutAccents = Normalizer.normalize(text, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
            return withoutAccents.replaceAll("[^\\x20-\\x7E]", "");
        }
    }

    private void sendEmailWithAttachment(String to, String subject, byte[] attachment, String name, String eventName)
            throws MessagingException, IOException {
        MimeMessage message = javaMailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(message, true); // true indica que tem anexo

        helper.setFrom("noreply@email.com");
        helper.setSubject(subject);
        helper.setTo(to);

        String template = loadEmailTemplate()
                .replace("#nome", name)
                .replace("#evento", eventName);

        helper.setText(template, true);
        helper.addAttachment("certificado.pdf", new ByteArrayResource(attachment), "application/pdf");

        javaMailSender.send(message);
    }

    public String loadEmailTemplate() throws IOException {
        ClassPathResource resource = new ClassPathResource("template-email.html");
        return new String(resource.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
    }
}
