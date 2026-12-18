import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpExchange;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;

    public class UPCValidatorServer {

        public static void main(String[] args) throws IOException {

            int port = Integer.parseInt(
                    System.getenv().getOrDefault("PORT", "8080")
            );

            HttpServer server = HttpServer.create(
                    new InetSocketAddress("0.0.0.0", port), 0
            );

            // HOMEPAGE
            server.createContext("/", exchange -> {

                if (!exchange.getRequestMethod().equalsIgnoreCase("GET")) {
                    send(exchange, 405, "Method not allowed.",
                            "text/plain; charset=UTF-8");
                    return;
                }

                String html = """
                <!DOCTYPE html>
                <html>
                <head>
                    <title>UPC Validator</title>

                    <meta name="viewport"
                          content="width=device-width, initial-scale=1">

                    <style>
                        * {
                            box-sizing: border-box;
                        }

                        body {
                            font-family: Arial, sans-serif;
                            background: #17243a;
                            display: flex;
                            justify-content: center;
                            align-items: center;
                            min-height: 100vh;
                            margin: 0;
                            padding: 20px;
                        }

                        .container {
                            background: white;
                            padding: 35px;
                            border-radius: 15px;
                            width: 100%;
                            max-width: 380px;
                            text-align: center;
                            box-shadow: 0 8px 25px rgba(0,0,0,0.2);
                        }

                        h1 {
                            color: #17243a;
                            margin-bottom: 10px;
                        }

                        p {
                            color: #666;
                        }

                        input {
                            width: 100%;
                            padding: 13px;
                            margin: 15px 0;
                            font-size: 17px;
                            text-align: center;
                            border: 1px solid #ccc;
                            border-radius: 7px;
                            outline: none;
                        }

                        input:focus {
                            border-color: #3156c9;
                        }

                        button {
                            width: 100%;
                            padding: 13px;
                            background: #3156c9;
                            color: white;
                            border: none;
                            border-radius: 7px;
                            cursor: pointer;
                            font-size: 16px;
                        }

                        button:hover {
                            background: #2443a5;
                        }

                        #result {
                            margin-top: 20px;
                            font-weight: bold;
                            font-size: 16px;
                        }

                        .footer {
                            margin-top: 25px;
                            font-size: 12px;
                            color: #999;
                        }
                    </style>
                </head>

                <body>

                    <div class="container">

                        <h1>UPC Validator</h1>

                        <p>
                            Enter a 12-digit UPC-A barcode
                            to check its validity.
                        </p>

                        <form id="form">

                            <input
                                type="text"
                                id="upc"
                                maxlength="12"
                                inputmode="numeric"
                                placeholder="Enter UPC code"
                                autocomplete="off"
                                required
                            >

                            <button type="submit">
                                Validate UPC
                            </button>

                        </form>

                        <div id="result"></div>

                        <div class="footer">
                            UPC-A Barcode Validation System
                        </div>

                    </div>

                    <script>

                        const form = document.getElementById("form");
                        const input = document.getElementById("upc");
                        const result = document.getElementById("result");

                        // ACCEPT NUMBERS ONLY
                        input.addEventListener("input", () => {

                            input.value = input.value
                                .replace(/\\D/g, "")
                                .slice(0, 12);

                        });

                        // VALIDATE UPC
                        form.addEventListener("submit", async (event) => {

                            event.preventDefault();

                            const upc = input.value;

                            if (!/^\\d{12}$/.test(upc)) {

                                result.textContent =
                                    "Please enter exactly 12 digits.";

                                result.style.color = "red";
                                return;
                            }

                            result.textContent = "Checking UPC...";
                            result.style.color = "#3156c9";

                            try {

                                const response = await fetch("/validate", {

                                    method: "POST",

                                    headers: {
                                        "Content-Type":
                                            "application/x-www-form-urlencoded"
                                    },

                                    body: new URLSearchParams({ upc })

                                });

                                const message = await response.text();

                                result.textContent = message;

                                result.style.color =
                                    message.startsWith("VALID")
                                        ? "green"
                                        : "red";

                            } catch (error) {

                                result.textContent =
                                    "Server connection error.";

                                result.style.color = "red";

                            }

                        });

                    </script>

                </body>
                </html>
                """;

                send(exchange, 200, html, "text/html; charset=UTF-8");

            });

            // UPC VALIDATION ENDPOINT
            server.createContext("/validate", exchange -> {

                if (!exchange.getRequestMethod().equalsIgnoreCase("POST")) {

                    send(exchange, 405,
                            "Method not allowed.",
                            "text/plain; charset=UTF-8");

                    return;
                }

                String body = new String(
                        exchange.getRequestBody().readAllBytes(),
                        StandardCharsets.UTF_8
                );

                String upc = "";

                for (String pair : body.split("&")) {

                    String[] parts = pair.split("=", 2);

                    if (parts.length == 2) {

                        String key = URLDecoder.decode(
                                parts[0], StandardCharsets.UTF_8
                        );

                        String value = URLDecoder.decode(
                                parts[1], StandardCharsets.UTF_8
                        );

                        if (key.equals("upc")) {
                            upc = value;
                        }
                    }
                }

                String message;

                if (isValidUPC(upc)) {

                    message =
                            "VALID UPC-A! The check digit is correct.";

                } else {

                    message =
                            "INVALID UPC-A! Please check the barcode.";

                }

                send(exchange, 200, message,
                        "text/plain; charset=UTF-8");

            });

            server.start();

            System.out.println("--------------------------------");
            System.out.println("UPC VALIDATOR SERVER STARTED");
            System.out.println("Homepage: http://localhost:" + port + "/");
            System.out.println("--------------------------------");

        }

        // UPC-A VALIDATION FORMULA
        public static boolean isValidUPC(String upc) {

            if (upc == null || !upc.matches("\\d{12}")) {
                return false;
            }

            int sumOdd = 0;
            int sumEven = 0;

            // PROCESS FIRST 11 DIGITS
            for (int i = 0; i < 11; i++) {

                int digit = upc.charAt(i) - '0';

                if (i % 2 == 0) {

                    sumOdd += digit;

                } else {

                    sumEven += digit;

                }

            }

            // MULTIPLY ODD POSITION SUM BY 3
            int total = (sumOdd * 3) + sumEven;

            // CALCULATE CHECK DIGIT
            int calculatedCheckDigit =
                    (10 - (total % 10)) % 10;

            // GET ACTUAL CHECK DIGIT
            int actualCheckDigit =
                    upc.charAt(11) - '0';

            return calculatedCheckDigit == actualCheckDigit;

        }

        // SEND HTTP RESPONSE
        private static void send(
                HttpExchange exchange,
                int status,
                String response,
                String contentType
        ) throws IOException {

            byte[] bytes = response.getBytes(StandardCharsets.UTF_8);

            exchange.getResponseHeaders().set(
                    "Content-Type", contentType
            );

            exchange.sendResponseHeaders(status, bytes.length);

            exchange.getResponseBody().write(bytes);

            exchange.close();

        }

    }

