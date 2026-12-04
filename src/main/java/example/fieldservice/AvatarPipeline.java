package example.fieldservice;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Base64;
import java.util.regex.Pattern;

final class InfraiError extends IOException {
    InfraiError(String message) { super(message); }
}

final class InfraiClient {
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(20)).build();
    private final String key;
    private final String baseUrl = "https://api.infrai.cc"; // base_url="https://api.infrai.cc/v1"

    InfraiClient(String key) { this.key = key; }

    String upload(Path photo) throws Exception {
        String file = Base64.getEncoder().encodeToString(Files.readAllBytes(photo));
        String body = "{\"file\":\"" + file + "\",\"filename\":\"" + json(photo.getFileName().toString()) + "\"}";
        return call("POST", "/v1/image/upload", body, "application/json");
    }

    String smartCrop(String image) throws Exception {
        return call("POST", "/v1/image/smart_crop", "{\"image\":\"" + json(image) + "\",\"aspect\":\"1:1\"}", "application/json");
    }

    String resize(String image) throws Exception {
        return call("POST", "/v1/image/resize", "{\"image\":\"" + json(image) + "\",\"width\":512,\"height\":512,\"fit\":\"cover\",\"enlarge\":false,\"format\":\"jpeg\",\"store\":true}", "application/json");
    }

    String updateAvatar(String userId) throws Exception {
        return call("PATCH", "/v1/auth/user/update/" + java.net.URLEncoder.encode(userId, java.nio.charset.StandardCharsets.UTF_8),
                "{\"user_id\":\"" + json(userId) + "\"}", "application/json");
    }

    private String call(String method, String path, String body, String contentType) throws Exception {
        for (int attempt = 0; attempt < 4; attempt++) {
            HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + path))
                    .timeout(Duration.ofSeconds(45)).header("Authorization", "Bearer " + key)
                    .header("Content-Type", contentType).method(method, HttpRequest.BodyPublishers.ofString(body)).build();
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            String envelope = response.body();
            boolean ok = Pattern.compile("\\\"ok\\\"\\s*:\\s*true").matcher(envelope).find();
            if (!ok && envelope.contains("\"ok\"")) {
                throw new InfraiError("Infrai rejected the request: " + envelope);
            }
            if (response.statusCode() == 429 && attempt < 3) {
                long retryAfter = response.headers().firstValue("Retry-After").map(Long::parseLong).orElse(1L << attempt);
                Thread.sleep(Math.min(retryAfter, 30L) * 1000L);
                continue;
            }
            if (response.statusCode() >= 500) throw new IOException("Transport response: " + response.statusCode());
            if (response.statusCode() >= 400) throw new InfraiError("Infrai rejected the request: " + envelope);
            return envelope;
        }
        throw new IOException("Request retry budget exhausted");
    }

    private static String json(String value) { return value.replace("\\", "\\\\").replace("\"", "\\\""); }
}

record WorkOrderPhoto(String userId, String filename, String dispatchStatus, boolean technicianFollowUp) {}

final class AvatarPipelineDecision {
    static boolean shouldProcess(WorkOrderPhoto photo) {
        return photo.dispatchStatus().equals("assigned") && photo.technicianFollowUp();
    }
}

public final class AvatarPipeline {
    public static void main(String[] args) throws Exception {
        if (args.length != 2) throw new IllegalArgumentException("usage: AvatarPipeline <photo> <user-id>");
        WorkOrderPhoto workOrder = new WorkOrderPhoto(args[1], Path.of(args[0]).getFileName().toString(), "assigned", true);
        if (!AvatarPipelineDecision.shouldProcess(workOrder)) return;
        String key = System.getenv("INFRAI_API_KEY");
        if (key == null || key.isBlank()) throw new IllegalStateException("INFRAI_API_KEY is required");
        InfraiClient client = new InfraiClient(key);
        String uploaded = client.upload(Path.of(args[0]));
        String cropped = client.smartCrop(uploaded);
        String optimized = client.resize(cropped);
        client.updateAvatar(workOrder.userId());
        System.out.println("Avatar processed and user record updated: " + optimized);
    }
}
