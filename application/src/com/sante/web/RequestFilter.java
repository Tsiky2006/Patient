package com.sante.web;

import com.sante.config.AppConfig;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.Set;
import java.util.UUID;

public class RequestFilter implements Filter {

    private static final Set<String> WRITES = Set.of(
            "/patients/creer",
            "/patients/enregistrer",
            "/patients/supprimer"
    );

    @Override
    public void doFilter(
            ServletRequest input,
            ServletResponse output,
            FilterChain chain
    ) throws IOException, ServletException {

        HttpServletRequest request =
                (HttpServletRequest) input;

        HttpServletResponse response =
                (HttpServletResponse) output;

        request.setCharacterEncoding("UTF-8");

        response.setHeader("Cache-Control", "no-store");
        response.setHeader("Referrer-Policy", "no-referrer");
        response.setHeader(
                "X-Content-Type-Options",
                "nosniff"
        );

        String path = request.getRequestURI()
                .substring(request.getContextPath().length());

        // Cette route est accessible depuis le telephone avec son jeton.
        if ("/api/patient".equals(path)) {
            if (!"GET".equals(request.getMethod())) {
                response.setHeader("Allow", "GET");
                response.sendError(405);
                return;
            }

            int id;

            try {
                id = Integer.parseInt(
                        request.getParameter("id")
                );
            } catch (NumberFormatException e) {
                response.sendError(400, "Identifiant invalide.");
                return;
            }

            if (!AppConfig.validQrToken(
                    id,
                    request.getParameter("token")
            )) {
                response.sendError(
                        403,
                        "Lien QR invalide."
                );
                return;
            }

            chain.doFilter(request, response);
            return;
        }

        // Les autres routes restent locales pour cette premiere version.
        String remote = request.getRemoteAddr();

        boolean local =
                "127.0.0.1".equals(remote)
                || "::1".equals(remote)
                || "0:0:0:0:0:0:0:1".equals(remote);

        if (!local) {
            response.sendError(
                    403,
                    "Cette page est accessible depuis le serveur uniquement."
            );
            return;
        }

        if (path.startsWith("/api/")) {
            if (!"GET".equals(request.getMethod())) {
                response.setHeader("Allow", "GET");
                response.sendError(405);
                return;
            }

            if (!AppConfig.get("api.token").equals(
                    request.getHeader("X-Api-Key")
            )) {
                response.sendError(
                        401,
                        "Cle API manquante ou incorrecte."
                );
                return;
            }

        } else {
            HttpSession session = request.getSession();

            if (session.getAttribute("csrf") == null) {
                session.setAttribute(
                        "csrf",
                        UUID.randomUUID().toString()
                );
            }

            if (WRITES.contains(path)) {
                if (!"POST".equals(request.getMethod())) {
                    response.setHeader("Allow", "POST");
                    response.sendError(405);
                    return;
                }

                if (!session.getAttribute("csrf").equals(
                        request.getParameter("csrf")
                )) {
                    response.sendError(
                            403,
                            "Formulaire expire : rechargez la page."
                    );
                    return;
                }

            } else if (!"GET".equals(request.getMethod())) {
                response.setHeader("Allow", "GET");
                response.sendError(405);
                return;
            }
        }

        chain.doFilter(request, response);
    }
}