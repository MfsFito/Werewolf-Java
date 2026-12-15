// TIO

package network;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

public class ProtocolParser {

    private static final String VERSION = "v1";

    public static String encodeFields(String... fields) {
        if (fields == null || fields.length == 0) {
            return "";
        }

        StringBuilder result = new StringBuilder();

        for (int i = 0; i < fields.length; i++) {
            if (i > 0) {
                result.append(":");
            }

            String value = fields[i] == null ? "" : fields[i];

            String encoded = Base64.getUrlEncoder()
                    .withoutPadding()
                    .encodeToString(value.getBytes(StandardCharsets.UTF_8));

            result.append(encoded);
        }

        return result.toString();
    }

    public static String[] decodeFields(String payload) {
        if (payload == null || payload.isEmpty()) {
            return new String[0];
        }

        String[] encodedFields = payload.split(":", -1);
        String[] result = new String[encodedFields.length];

        for (int i = 0; i < encodedFields.length; i++) {
            byte[] decoded = Base64.getUrlDecoder()
                    .decode(encodedFields[i]);

            result[i] = new String(decoded, StandardCharsets.UTF_8);
        }

        return result;
    }

    public static NetworkMessage parse(String line) {
        if (line == null || line.length() > 16384) {
            throw new IllegalArgumentException("Pesan jaringan tidak valid.");
        }

        String[] parts = line.split("\\|", 6);

        if (parts.length != 6 || !VERSION.equals(parts[0])) {
            throw new IllegalArgumentException("Format pesan tidak sesuai.");
        }

        MessageType type = MessageType.valueOf(parts[1]);

        int matchId = Integer.parseInt(parts[2]);
        int phaseId = Integer.parseInt(parts[3]);
        int requestId = Integer.parseInt(parts[4]);

        String[] fields = decodeFields(parts[5]);

        return new NetworkMessage(
            type,
            matchId,
            phaseId,
            requestId,
            fields
        );
    }
}