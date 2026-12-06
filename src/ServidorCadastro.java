import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.*;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ServidorCadastro {

    // Credenciais lidas das variáveis de ambiente (padrão local: admin / 123456)
    private static final String ADMIN_USER = System.getenv().getOrDefault("ADMIN_USER", "admin");
    private static final String ADMIN_PASS = System.getenv().getOrDefault("ADMIN_PASS", "123456");

    // Armazena os tokens válidos em memória
    private static final Set<String> SESSOES_ATIVAS = ConcurrentHashMap.newKeySet();

    public static void main(String[] args) throws IOException {
        int porta = Integer.parseInt(System.getenv().getOrDefault("PORT", "8080"));
        HttpServer server = HttpServer.create(new InetSocketAddress("0.0.0.0", porta), 0);

        server.createContext("/api/login", ServidorCadastro::tratarLogin);
        server.createContext("/api/pessoas", ServidorCadastro::tratarRequisicaoApi);
        server.createContext("/", ServidorCadastro::servirArquivosWeb);

        server.setExecutor(null);
        server.start();
        System.out.println("Servidor protegido rodando na porta " + porta);
    }

    private static void tratarLogin(HttpExchange exchange) throws IOException {
        configurarCors(exchange);
        if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(204, -1);
            return;
        }

        if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
            enviarResposta(exchange, 405, "{\"erro\":\"Metodo nao permitido\"}");
            return;
        }

        String corpo = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        String usuario = extrairCampoJson(corpo, "usuario");
        String senha = extrairCampoJson(corpo, "senha");

        if (ADMIN_USER.equals(usuario) && ADMIN_PASS.equals(senha)) {
            String token = UUID.randomUUID().toString();
            SESSOES_ATIVAS.add(token);
            enviarResposta(exchange, 200, "{\"token\":\"" + token + "\"}");
        } else {
            enviarResposta(exchange, 401, "{\"erro\":\"Usuario ou senha invalidos\"}");
        }
    }

    private static boolean estaAutenticado(HttpExchange exchange) {
        String authHeader = exchange.getRequestHeaders().getFirst("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String token = authHeader.substring(7).trim();
            return SESSOES_ATIVAS.contains(token);
        }
        return false;
    }

    private static void tratarRequisicaoApi(HttpExchange exchange) throws IOException {
        configurarCors(exchange);
        String metodo = exchange.getRequestMethod();

        if ("OPTIONS".equalsIgnoreCase(metodo)) {
            exchange.sendResponseHeaders(204, -1);
            return;
        }

        // Bloqueia qualquer acesso sem token válido
        if (!estaAutenticado(exchange)) {
            enviarResposta(exchange, 401, "{\"erro\":\"Acesso nao autorizado. Faca login.\"}");
            return;
        }

        try {
            if ("GET".equalsIgnoreCase(metodo)) {
                listarPessoas(exchange);
            } else if ("POST".equalsIgnoreCase(metodo)) {
                cadastrarPessoa(exchange);
            } else if ("DELETE".equalsIgnoreCase(metodo)) {
                excluirPessoa(exchange);
            } else {
                enviarResposta(exchange, 405, "{\"erro\":\"Metodo nao permitido\"}");
            }
        } catch (SQLIntegrityConstraintViolationException e) {
            enviarResposta(exchange, 409, "{\"erro\":\"Codigo ou e-mail ja cadastrado\"}");
        } catch (Exception e) {
            e.printStackTrace();
            enviarResposta(exchange, 500, "{\"erro\":\"Erro interno no servidor\"}");
        }
    }

    private static void servirArquivosWeb(HttpExchange exchange) throws IOException {
        String caminho = exchange.getRequestURI().getPath();
        if ("/".equals(caminho)) {
            caminho = "/index.html";
        }

        Path arquivo = Path.of("public", caminho.substring(1)).normalize();

        if (!arquivo.startsWith(Path.of("public")) || !Files.exists(arquivo) || Files.isDirectory(arquivo)) {
            enviarResposta(exchange, 404, "Arquivo nao encontrado");
            return;
        }

        String contentType = "text/plain; charset=UTF-8";
        if (caminho.endsWith(".html"))
            contentType = "text/html; charset=UTF-8";
        else if (caminho.endsWith(".css"))
            contentType = "text/css; charset=UTF-8";
        else if (caminho.endsWith(".js"))
            contentType = "application/javascript; charset=UTF-8";

        byte[] bytes = Files.readAllBytes(arquivo);
        exchange.getResponseHeaders().add("Content-Type", contentType);
        exchange.sendResponseHeaders(200, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static void listarPessoas(HttpExchange exchange) throws SQLException, IOException {
        String sql = "SELECT codigo, nome, email, data_nascimento FROM pessoas";
        StringBuilder json = new StringBuilder("[");

        try (Connection conn = ConexaoDB.conectar();
                PreparedStatement stmt = conn.prepareStatement(sql);
                ResultSet rs = stmt.executeQuery()) {

            boolean primeiro = true;
            while (rs.next()) {
                if (!primeiro)
                    json.append(",");
                json.append(String.format(
                        "{\"codigo\":\"%s\",\"nome\":\"%s\",\"email\":\"%s\",\"dataNascimento\":\"%s\"}",
                        escaparJson(rs.getString("codigo")),
                        escaparJson(rs.getString("nome")),
                        escaparJson(rs.getString("email")),
                        rs.getString("data_nascimento")));
                primeiro = false;
            }
        }
        json.append("]");
        enviarResposta(exchange, 200, json.toString());
    }

    private static void cadastrarPessoa(HttpExchange exchange) throws SQLException, IOException {
        String corpo = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);

        String codigo = extrairCampoJson(corpo, "codigo");
        String nome = extrairCampoJson(corpo, "nome");
        String email = extrairCampoJson(corpo, "email");
        String dataNascimento = extrairCampoJson(corpo, "dataNascimento");

        String sql = "INSERT INTO pessoas (codigo, nome, email, data_nascimento) VALUES (?, ?, ?, ?)";

        try (Connection conn = ConexaoDB.conectar();
                PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, codigo);
            stmt.setString(2, nome);
            stmt.setString(3, email);
            stmt.setDate(4, Date.valueOf(dataNascimento));
            stmt.executeUpdate();
        }

        enviarResposta(exchange, 201, "{\"mensagem\":\"Cadastrado com sucesso\"}");
    }

    private static void excluirPessoa(HttpExchange exchange) throws SQLException, IOException {
        String caminho = exchange.getRequestURI().getPath();
        String[] partes = caminho.split("/");
        String codigo = partes[partes.length - 1];

        String sql = "DELETE FROM pessoas WHERE codigo = ?";

        try (Connection conn = ConexaoDB.conectar();
                PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, codigo);
            stmt.executeUpdate();
        }

        enviarResposta(exchange, 204, "");
    }

    private static void configurarCors(HttpExchange exchange) {
        exchange.getResponseHeaders().add("Access-Control-Allow-Origin", "*");
        exchange.getResponseHeaders().add("Access-Control-Allow-Methods", "GET, POST, DELETE, OPTIONS");
        exchange.getResponseHeaders().add("Access-Control-Allow-Headers", "Content-Type, Authorization");
    }

    private static String extrairCampoJson(String json, String chave) {
        Pattern pattern = Pattern.compile("\"" + chave + "\"\\s*:\\s*\"([^\"]*)\"");
        Matcher matcher = pattern.matcher(json);
        return matcher.find() ? matcher.group(1) : "";
    }

    private static String escaparJson(String valor) {
        return valor == null ? "" : valor.replace("\"", "\\\"");
    }

    private static void enviarResposta(HttpExchange exchange, int status, String resposta) throws IOException {
        if (status == 204) {
            exchange.sendResponseHeaders(204, -1);
            return;
        }
        byte[] bytes = resposta.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "application/json; charset=UTF-8");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }
}