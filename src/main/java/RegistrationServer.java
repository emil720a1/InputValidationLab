import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.Map;

/** Навчальний сервер: перевіряє дані, але не створює облікових записів. */
public class RegistrationServer {
    private static final int LIMIT = 16_384;

    public static void main(String[] args) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 8080), 0);
        server.createContext("/", RegistrationServer::handle);
        server.start();
        System.out.println("Відкрийте http://127.0.0.1:8080/ (зупинка: Ctrl+C)");
    }

    private static void handle(HttpExchange exchange) throws IOException {
        try {
            if (!exchange.getRequestURI().getPath().equals("/")) {
                respond(exchange, 404, "Сторінку не знайдено");
                return;
            }
            if (exchange.getRequestMethod().equals("GET")) {
                respond(exchange, 200, page(Map.of(), Map.of(), false));
                return;
            }
            if (!exchange.getRequestMethod().equals("POST")) {
                respond(exchange, 405, "Метод не підтримується");
                return;
            }
            String contentType = exchange.getRequestHeaders().getFirst("Content-Type");
            if (contentType == null
                    || !contentType.toLowerCase().startsWith("application/x-www-form-urlencoded")) {
                respond(exchange, 415, "Непідтримуваний формат даних");
                return;
            }
            byte[] body = exchange.getRequestBody().readNBytes(LIMIT + 1);
            if (body.length > LIMIT) {
                respond(exchange, 413, "Завеликий запит");
                return;
            }
            Map<String, String> data = new LinkedHashMap<>();
            try {
                for (String pair : new String(body, StandardCharsets.UTF_8).split("&")) {
                    String[] parts = pair.split("=", 2);
                    String key = URLDecoder.decode(parts[0], StandardCharsets.UTF_8);
                    String value = URLDecoder.decode(parts.length > 1 ? parts[1] : "", StandardCharsets.UTF_8);
                    if (data.putIfAbsent(key, value) != null) {
                        respond(exchange, 400, "Поле надіслано повторно");
                        return;
                    }
                }
            } catch (IllegalArgumentException e) {
                respond(exchange, 400, "Некоректне кодування даних");
                return;
            }
            Map<String, String> errors = validate(data);
            data.remove("password");
            respond(exchange, errors.isEmpty() ? 200 : 400, page(data, errors, errors.isEmpty()));
        } finally {
            exchange.close();
        }
    }

    static Map<String, String> validate(Map<String, String> data) {
        Map<String, String> errors = new LinkedHashMap<>();
        String login = data.getOrDefault("login", "");
        String name = data.getOrDefault("name", "");
        String email = data.getOrDefault("email", "");
        String password = data.getOrDefault("password", "");
        String phone = data.getOrDefault("phone", "");
        String date = data.getOrDefault("birthDate", "");

        if (login.isBlank() || login.length() < 5 || login.length() > 64) {
            errors.put("login", "Логін: від 5 до 64 символів.");
        }
        if (!name.matches("\\p{L}{1,100}")) {
            errors.put("name", "Ім’я має містити лише літери (1–100 символів).");
        }
        if (email.length() > 254
                || !email.matches("[^\\s@]+@[^\\s@.]+(?:\\.[^\\s@.]+)+")) {
            errors.put("email", "Введіть пошту у форматі name@example.com.");
        }
        if (password.length() < 8 || password.length() > 128
                || password.codePoints().noneMatch(Character::isUpperCase)
                || password.codePoints().noneMatch(Character::isDigit)) {
            errors.put("password", "Пароль: 8–128 символів, хоча б одна велика літера та цифра.");
        }
        if (!phone.matches("\\+?[0-9]{10,15}")) {
            errors.put("phone", "Телефон: 10–15 цифр, можна почати зі знака +.");
        }

        try {
            if (!date.matches("\\d{4}-\\d{2}-\\d{2}")) {
                throw new DateTimeParseException("format", date, 0);
            }
            LocalDate parsed = LocalDate.parse(date);
            if (parsed.isAfter(LocalDate.now()) || parsed.getYear() < 1900) {
                errors.put("birthDate", "Дата має бути не раніше 1900 року та не в майбутньому.");
            }
        } catch (DateTimeParseException ex) {
            errors.put("birthDate", "Введіть дійсну дату у форматі РРРР-ММ-ДД.");
        }
        return errors;
    }

    private static String escape(String value) {
        return value.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }

    private static String field(
            String key,
            String label,
            String type,
            Map<String, String> data,
            Map<String, String> errors) {
        String value = key.equals("password") ? "" : data.getOrDefault(key, "");
        String error = errors.getOrDefault(key, "");

        return "<div class=field>"
                + "<label for='" + key + "'>" + label + "</label>"
                + "<input id='" + key + "' name='" + key + "' type='" + type + "'"
                + " value='" + escape(value) + "' required"
                + " aria-describedby='" + key + "-error'>"
                + "<span class=error id='" + key + "-error'>" + escape(error) + "</span>"
                + "</div>";
    }

    private static String page(Map<String, String> data, Map<String, String> errors, boolean success) {
        return """
            <!doctype html>
            <html lang='uk'>
            <head>
                <meta charset='utf-8'>
                <meta name='viewport' content='width=device-width,initial-scale=1'>
                <title>Валідація даних</title>
                <style>
                    * { box-sizing: border-box; }
                    body { margin: 0; background: #f3f6fa; color: #182538; font: 16px system-ui, sans-serif; }
                    .wrap { max-width: 620px; margin: 45px auto; padding: 32px; background: white;
                        border-radius: 16px; box-shadow: 0 10px 32px #22334418; }
                    h1 { margin: 0 0 8px; font-size: 28px; }
                    p { line-height: 1.5; color: #536174; }
                    .field { margin: 17px 0; }
                    label { font-weight: 600; display: block; margin-bottom: 6px; }
                    input { width: 100%; padding: 11px; border: 1px solid #aab6c4;
                        border-radius: 7px; font: inherit; }
                    input:focus { outline: 2px solid #3675d1; }
                    button { background: #245ec0; color: white; border: 0; border-radius: 7px;
                        padding: 12px 20px; font: inherit; cursor: pointer; }
                    .error { color: #b32222; display: block; font-size: 14px; margin-top: 4px; min-height: 1em; }
                    .success { background: #e6f6e9; padding: 14px; border-radius: 8px; color: #176b30; }
                    .note { font-size: 14px; }
                    @media (max-width: 650px) {
                        .wrap { margin: 0; min-height: 100vh; border-radius: 0; padding: 24px; }
                    }
            </style></head><body><main class='wrap'><h1>Перевірка реєстраційних даних</h1><p>Навчальна форма перевіряє введені дані. Обліковий запис не створюється.</p>
            """ + (success ? "<p class='success' role='status'>Дані пройшли перевірку на сервері.</p>" : "") +
            "<form method='post' action='/' id='registration' novalidate>" +
            field("login", "Логін", "text", data, errors) + field("name", "Ім’я", "text", data, errors) +
            field("email", "Електронна пошта", "email", data, errors) + field("password", "Пароль", "password", data, errors) +
            field("phone", "Телефон", "tel", data, errors) + field("birthDate", "Дата народження", "date", data, errors) +
            "<button type='submit'>Перевірити дані</button><p class='note'>Пароль не зберігається; для прикладу використовуйте вигаданий пароль.</p></form>" +
            """
            <script>
            document.getElementById('registration').addEventListener('submit', function(event) {
              const get = id => document.getElementById(id).value;
              const errors = {};
              if (!get('login').trim() || get('login').length < 5 || get('login').length > 64) errors.login='Логін: від 5 до 64 символів.';
              if (!/^\\p{L}{1,100}$/u.test(get('name'))) errors.name='Ім’я має містити лише літери (1–100 символів).';
              if (get('email').length > 254 || !/^[^\\s@]+@[^\\s@.]+(?:\\.[^\\s@.]+)+$/.test(get('email'))) errors.email='Введіть пошту у форматі name@example.com.';
              const pass = get('password');
              if (pass.length < 8 || pass.length > 128
                  || !/\\p{Lu}/u.test(pass) || !/\\p{Nd}/u.test(pass)) {
                errors.password = 'Пароль: 8–128 символів, хоча б одна велика літера та цифра.';
              }
              if (!/^\\+?[0-9]{10,15}$/.test(get('phone'))) errors.phone='Телефон: 10–15 цифр, можна почати зі знака +.';
              const date = get('birthDate');
              const now = new Date();
              const today = now.getFullYear() + '-'
                  + String(now.getMonth() + 1).padStart(2, '0') + '-'
                  + String(now.getDate()).padStart(2, '0');
              if (!/^\\d{4}-\\d{2}-\\d{2}$/.test(date) || date < '1900-01-01' || date > today) errors.birthDate='Введіть дійсну дату не раніше 1900 року та не в майбутньому.';
              document.querySelectorAll('.error').forEach(e=>e.textContent='');
              for (const [key,message] of Object.entries(errors)) document.getElementById(key+'-error').textContent=message;
              if (Object.keys(errors).length) {event.preventDefault(); document.getElementById(Object.keys(errors)[0]).focus();}
            });
            </script></main></body></html>
            """;
    }
    private static void respond(HttpExchange exchange, int status, String html) throws IOException {
        byte[] bytes = html.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
        exchange.getResponseHeaders().set("Cache-Control", "no-store");
        exchange.sendResponseHeaders(status, bytes.length);
        exchange.getResponseBody().write(bytes);
    }
}
