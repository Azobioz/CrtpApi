import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;

class CrptApi {

    private static final String BASE_URL = "https://ismp.crpt.ru/api/v3/lk/documents/create";
    private final HttpClient httpClient;
    private final Limit rateLimiter;

    public CrptApi(TimeUnit timeUnit, int requestLimit) {
        if (requestLimit <= 0) {
            throw new IllegalArgumentException("Request limit must be > 0");
        }
        this.httpClient = HttpClient.newHttpClient();
        this.rateLimiter = new Limit(timeUnit, requestLimit);
    }

    public String createDocument(Document document, String signature) throws IOException, InterruptedException {
        Objects.requireNonNull(document, "document must not be null");
        Objects.requireNonNull(signature, "signature must not be null");

        rateLimiter.acquire();

        String requestBody = "{"
                + "\"documen1t\": " + document.toJson() + ","
                + "\"signature\": \"" + replaceToCorrectFormat(signature) + "\""
                + "}";

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL))
                .header("Accept", "application/json") //Content-Type
                .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

        return response.body();
    }

    public static class Document {
        private final Description description;
        private final String docId;
        private final String docStatus;
        private final String docType;
        private final String importRequest;
        private final String ownerInn;
        private final String participantInn;
        private final String producerInn;
        private final String productionDate;
        private final String productionType;
        private final List<Product> products;
        private final String regDate;
        private final String regNumber;

        public Document(Description description,
                        String docId,
                        String docStatus,
                        String docType,
                        String importRequest,
                        String ownerInn,
                        String participantInn,
                        String producerInn,
                        String productionDate,
                        String productionType,
                        List<Product> products,
                        String regDate,
                        String regNumber) {
            this.description = description;
            this.docId = docId;
            this.docStatus = docStatus;
            this.docType = docType;
            this.importRequest = importRequest;
            this.ownerInn = ownerInn;
            this.participantInn = participantInn;
            this.producerInn = producerInn;
            this.productionDate = productionDate;
            this.productionType = productionType;
            this.products = products;
            this.regDate = regDate;
            this.regNumber = regNumber;
        }

        public String toJson() {
            StringBuilder sb = new StringBuilder();
            sb.append("{")
                    .append("\"description\":").append(description.toJson()).append(",")
                    .append("\"doc_id\":\"").append(replaceToCorrectFormat(docId)).append("\",")
                    .append("\"doc_status\":\"").append(replaceToCorrectFormat(docStatus)).append("\",")
                    .append("\"doc_type\":\"").append(replaceToCorrectFormat(docType)).append("\",")
                    .append("\"importRequest\":").append(importRequest).append(",")
                    .append("\"owner_inn\":\"").append(replaceToCorrectFormat(ownerInn)).append("\",")
                    .append("\"participant_inn\":\"").append(replaceToCorrectFormat(participantInn)).append("\",")
                    .append("\"producer_inn\":\"").append(replaceToCorrectFormat(producerInn)).append("\",")
                    .append("\"production_date\":\"").append(replaceToCorrectFormat(productionDate)).append("\",")
                    .append("\"production_type\":\"").append(replaceToCorrectFormat(productionType)).append("\",")
                    .append("\"products\":[");
            for (int i = 0; i < products.size(); i++) {
                sb.append(products.get(i).toJson());
                if (i < products.size() - 1) {
                    sb.append(",");
                }
            }
            sb.append("],")
                    .append("\"reg_date\":\"").append(replaceToCorrectFormat(regDate)).append("\",")
                    .append("\"reg_number\":\"").append(replaceToCorrectFormat(regNumber)).append("\"")
                    .append("}");
            return sb.toString();
        }
    }

    public static class Description {
        private final String participantInn;

        public Description(String participantInn) {
            this.participantInn = participantInn;
        }

        public String toJson() {
            return "{\"participantInn\":\"" + replaceToCorrectFormat(participantInn) + "\"}";
        }
    }

    public static class Product {
        private final String certificateDocument;
        private final String certificateDocumentDate;
        private final String certificateDocumentNumber;
        private final String ownerInn;
        private final String producerInn;
        private final String productionDate;
        private final String tnvedCode;
        private final String uitCode;
        private final String uituCode;

        public Product(String certificateDocument,
                       String certificateDocumentDate,
                       String certificateDocumentNumber,
                       String ownerInn,
                       String producerInn,
                       String productionDate,
                       String tnvedCode,
                       String uitCode,
                       String uituCode) {
            this.certificateDocument = certificateDocument;
            this.certificateDocumentDate = certificateDocumentDate;
            this.certificateDocumentNumber = certificateDocumentNumber;
            this.ownerInn = ownerInn;
            this.producerInn = producerInn;
            this.productionDate = productionDate;
            this.tnvedCode = tnvedCode;
            this.uitCode = uitCode;
            this.uituCode = uituCode;
        }

        public String toJson() {
            return "{"
                    + "\"certificate_document\":\"" + replaceToCorrectFormat(certificateDocument) + "\","
                    + "\"certificate_document_date\":\"" + replaceToCorrectFormat(certificateDocumentDate) + "\","
                    + "\"certificate_document_number\":\"" + replaceToCorrectFormat(certificateDocumentNumber) + "\","
                    + "\"owner_inn\":\"" + replaceToCorrectFormat(ownerInn) + "\","
                    + "\"producer_inn\":\"" + replaceToCorrectFormat(producerInn) + "\","
                    + "\"production_date\":\"" + replaceToCorrectFormat(productionDate) + "\","
                    + "\"tnved_code\":\"" + replaceToCorrectFormat(tnvedCode) + "\","
                    + "\"uit_code\":\"" + replaceToCorrectFormat(uitCode) + "\","
                    + "\"uitu_code\":\"" + replaceToCorrectFormat(uituCode) + "\""
                    + "}";
        }
    }

    private static String replaceToCorrectFormat(String value) {
        if (value == null) {
            return "";
        }
        else {
            return value.replace("\"", "\\\"");
        }
    }

    private static class Limit {
        private final int requestLimit;
        private final long intervalMillis;
        private final Semaphore semaphore;
        private volatile long periodOfTime;

        Limit(TimeUnit timeUnit, int requestLimit) {
            this.requestLimit = requestLimit;
            this.intervalMillis = timeUnit.toMillis(1);
            this.semaphore = new Semaphore(requestLimit, true);
            this.periodOfTime = Instant.now().toEpochMilli();
        }

        void acquire() throws InterruptedException {
            synchronized (this) {
                long now = Instant.now().toEpochMilli();
                if (now - periodOfTime >= intervalMillis) {
                    semaphore.drainPermits();
                    semaphore.release(requestLimit);
                    periodOfTime = now;
                }
            }
            semaphore.acquire();
        }
    }
}
