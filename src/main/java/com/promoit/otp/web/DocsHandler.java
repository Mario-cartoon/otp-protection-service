package com.promoit.otp.web;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

/**
 * Отдаёт лёгкие HTML- и OpenAPI-страницы документации.
 */
public class DocsHandler implements HttpHandler {
    private static final String OPENAPI_JSON = """
            {
              "openapi": "3.0.3",
              "info": {
                "title": "OTP Protection Service API",
                "version": "1.0.0",
                "description": "Swagger-like documentation for the OTP protection service."
              },
              "servers": [
                { "url": "http://localhost:8080" }
              ],
              "paths": {
                "/api/auth/register": {
                  "post": {
                    "summary": "Register a new user",
                    "description": "Creates a user and lets you mark it as admin with a boolean flag.",
                    "requestBody": {
                      "required": true,
                      "content": {
                        "application/json": {
                          "schema": {
                            "type": "object",
                            "required": ["login", "password"],
                            "properties": {
                              "login": { "type": "string", "example": "user1" },
                              "password": { "type": "string", "example": "adminpass" },
                              "is_admin": { "type": "boolean", "example": false }
                            }
                          },
                          "example": { "login": "user1", "password": "adminpass", "is_admin": false }
                        }
                      }
                    }
                  }
                },
                "/api/auth/login": {
                  "post": {
                    "summary": "Login and receive an access token",
                    "requestBody": {
                      "required": true,
                      "content": {
                        "application/json": {
                          "schema": {
                            "type": "object",
                            "required": ["login", "password"],
                            "properties": {
                              "login": { "type": "string", "example": "user1" },
                              "password": { "type": "string", "example": "adminpass" }
                            }
                          },
                          "example": { "login": "user1", "password": "adminpass" }
                        }
                      }
                    }
                  }
                },
                "/api/admin/otp-config": {
                  "put": {
                    "summary": "Update OTP configuration",
                    "security": [{ "bearerAuth": [] }],
                    "requestBody": {
                      "required": true,
                      "content": {
                        "application/json": {
                          "schema": {
                            "type": "object",
                            "required": ["codeLength", "ttlSeconds", "cleanupIntervalSeconds"],
                            "properties": {
                              "codeLength": { "type": "integer", "example": 6 },
                              "ttlSeconds": { "type": "integer", "example": 300 },
                              "cleanupIntervalSeconds": { "type": "integer", "example": 60 }
                            }
                          },
                          "example": {
                            "codeLength": 6,
                            "ttlSeconds": 300,
                            "cleanupIntervalSeconds": 60
                          }
                        }
                      }
                    }
                  }
                },
                "/api/admin/users": {
                  "get": {
                    "summary": "Get all non-admin users",
                    "security": [{ "bearerAuth": [] }],
                    "parameters": []
                  }
                },
                "/api/admin/users/{id}": {
                  "delete": {
                    "summary": "Delete a user and their OTP codes",
                    "security": [{ "bearerAuth": [] }],
                    "parameters": [
                      {
                        "name": "id",
                        "in": "path",
                        "required": true,
                        "schema": { "type": "integer" },
                        "description": "Numeric user identifier"
                      }
                    ]
                  }
                },
                "/api/otp/generate": {
                  "post": {
                    "summary": "Generate OTP for an operation",
                    "security": [{ "bearerAuth": [] }],
                    "requestBody": {
                      "required": true,
                      "content": {
                        "application/json": {
                          "schema": {
                            "type": "object",
                            "required": ["operationId"],
                            "properties": {
                              "userId": { "type": "integer", "description": "Optional. Defaults to current user." },
                              "operationId": { "type": "string", "example": "payment-123" },
                              "channel": {
                                "type": "string",
                                "enum": ["FILE", "SMS", "EMAIL"],
                                "example": "FILE"
                              },
                              "destination": {
                                "type": "string",
                                "description": "Target email address for EMAIL or phone number for SMS",
                                "example": "user@example.com"
                              }
                            }
                          },
                          "example": {
                            "operationId": "payment-123",
                            "channel": "FILE",
                            "destination": "user@example.com"
                          }
                        }
                      }
                    }
                  }
                },
                "/api/otp/validate": {
                  "post": {
                    "summary": "Validate an OTP code",
                    "security": [{ "bearerAuth": [] }],
                    "requestBody": {
                      "required": true,
                      "content": {
                        "application/json": {
                          "schema": {
                            "type": "object",
                            "required": ["otpId", "code"],
                            "properties": {
                              "otpId": { "type": "integer", "example": 1 },
                              "code": { "type": "string", "example": "123456" }
                            }
                          },
                          "example": { "otpId": 1, "code": "123456" }
                        }
                      }
                    }
                  }
                }
              },
              "components": {
                "securitySchemes": {
                  "bearerAuth": {
                    "type": "http",
                    "scheme": "bearer",
                    "bearerFormat": "JWT"
                  }
                }
              }
            }
            """;

    private static final String HTML = """
            <!doctype html>
            <html lang="ru">
            <head>
              <meta charset="utf-8">
              <meta name="viewport" content="width=device-width, initial-scale=1">
              <title>OTP Protection Service Docs</title>
              <style>
                :root {
                  --bg: #0b1020;
                  --panel: #121a33;
                  --text: #eef2ff;
                  --muted: #a6b0d0;
                  --accent: #7dd3fc;
                  --border: rgba(255,255,255,.12);
                }
                * { box-sizing: border-box; }
                body {
                  margin: 0;
                  font-family: Inter, ui-sans-serif, system-ui, -apple-system, BlinkMacSystemFont, "Segoe UI", sans-serif;
                  background: radial-gradient(circle at top, #172554, var(--bg) 55%);
                  color: var(--text);
                  min-height: 100vh;
                }
                main {
                  max-width: 1100px;
                  margin: 0 auto;
                  padding: 48px 20px 64px;
                }
                .hero {
                  display: grid;
                  gap: 14px;
                  padding: 28px;
                  border: 1px solid var(--border);
                  border-radius: 24px;
                  background: rgba(18,26,51,.82);
                  backdrop-filter: blur(12px);
                  box-shadow: 0 20px 60px rgba(0,0,0,.35);
                }
                h1 {
                  margin: 0;
                  font-size: clamp(2rem, 4vw, 3.8rem);
                  line-height: 1;
                }
                p { margin: 0; color: var(--muted); max-width: 70ch; }
                .links {
                  display: flex;
                  flex-wrap: wrap;
                  gap: 12px;
                  margin-top: 12px;
                }
                a {
                  color: var(--text);
                  text-decoration: none;
                  border: 1px solid var(--border);
                  border-radius: 999px;
                  padding: 10px 14px;
                  background: rgba(255,255,255,.04);
                }
                a:hover { border-color: var(--accent); }
                .grid {
                  display: grid;
                  grid-template-columns: repeat(auto-fit, minmax(280px, 1fr));
                  gap: 16px;
                  margin-top: 24px;
                }
                section.card {
                  padding: 18px;
                  border-radius: 20px;
                  border: 1px solid var(--border);
                  background: rgba(10,16,32,.7);
                }
                h2 {
                  margin: 0 0 12px;
                  font-size: 1.1rem;
                }
                code, pre {
                  font-family: ui-monospace, SFMono-Regular, Menlo, Monaco, Consolas, monospace;
                }
                pre {
                  overflow-x: auto;
                  padding: 14px;
                  border-radius: 16px;
                  background: rgba(255,255,255,.05);
                  border: 1px solid var(--border);
                }
              </style>
            </head>
            <body>
              <main>
                <div class="hero">
                  <h1>OTP Protection Service</h1>
                  <p>Swagger-like documentation for registration, login, OTP generation, OTP validation and admin operations.</p>
                  <div class="links">
                    <a href="/openapi.json">OpenAPI JSON</a>
                    <a href="/health">Health</a>
                    <a href="/api/auth/register">API base</a>
                  </div>
                </div>

                <div class="grid">
                  <section class="card">
                    <h2>Auth</h2>
                    <pre>POST /api/auth/register
POST /api/auth/login

POST /api/auth/register body:
{
  "login": "user1",
  "password": "adminpass",
  "is_admin": false
}

POST /api/auth/login body:
{
  "login": "user1",
  "password": "adminpass"
}</pre>
                  </section>
                  <section class="card">
                    <h2>Admin</h2>
                    <pre>Authorization: Bearer &lt;token&gt;

PUT /api/admin/otp-config body:
{
  "codeLength": 6,
  "ttlSeconds": 300,
  "cleanupIntervalSeconds": 60
}

GET /api/admin/users

DELETE /api/admin/users/{id}</pre>
                  </section>
                  <section class="card">
                    <h2>OTP</h2>
                    <pre>Authorization: Bearer &lt;token&gt;

POST /api/otp/generate body:
{
  "operationId": "payment-123",
  "channel": "FILE",
  "destination": "user@example.com"
}

POST /api/otp/validate body:
{
  "otpId": 1,
  "code": "123456"
}</pre>
                  </section>
                  <section class="card">
                    <h2>Headers</h2>
                    <pre>Content-Type: application/json
Authorization: Bearer &lt;token&gt;</pre>
                  </section>
                  <section class="card">
                    <h2>Notes</h2>
                    <pre>• Админа можно создать только один раз
• OTP статусы: ACTIVE, EXPIRED, USED
• GET /health без токена
• /docs и /openapi.json без токена</pre>
                  </section>
                </div>
              </main>
            </body>
            </html>
            """;

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        String path = exchange.getRequestURI().getPath();
        if ("/".equals(path) || "/docs".equals(path)) {
            sendHtml(exchange, 200, HTML);
            return;
        }
        if ("/openapi.json".equals(path)) {
            sendJson(exchange, 200, OPENAPI_JSON);
            return;
        }
        sendJson(exchange, 404, "{\"error\":\"Not found\"}");
    }

    private void sendHtml(HttpExchange exchange, int status, String body) throws IOException {
        byte[] payload = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "text/html; charset=utf-8");
        exchange.sendResponseHeaders(status, payload.length);
        try (OutputStream output = exchange.getResponseBody()) {
            output.write(payload);
        } finally {
            exchange.close();
        }
    }

    private void sendJson(HttpExchange exchange, int status, String body) throws IOException {
        byte[] payload = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.sendResponseHeaders(status, payload.length);
        try (OutputStream output = exchange.getResponseBody()) {
            output.write(payload);
        } finally {
            exchange.close();
        }
    }
}
