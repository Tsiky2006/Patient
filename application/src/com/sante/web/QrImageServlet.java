package com.sante.web;

import com.sante.config.AppConfig;

import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class QrImageServlet extends HttpServlet {

    @Override
    protected void doGet(
            HttpServletRequest request,
            HttpServletResponse response
    ) throws IOException {

        try {
            int id = Integer.parseInt(
                    request.getParameter("id")
            );

            Path file = AppConfig.qrPath(id);

            if (!Files.isRegularFile(file)) {
                response.sendError(
                        404,
                        "QR code pas encore genere."
                );
                return;
            }

            response.setContentType("image/jpeg");

            Files.copy(file, response.getOutputStream());

        } catch (IllegalArgumentException e) {
            response.sendError(
                    400,
                    "Identifiant invalide."
            );
        }
    }
}