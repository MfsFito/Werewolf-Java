// TIO

package network;

public class NetworkMessage {

    private final MessageType type;
    private final int matchId;
    private final int phaseId;
    private final int requestId;
    private final String[] fields;

    public NetworkMessage(
            MessageType type,
            int matchId,
            int phaseId,
            int requestId,
            String... fields
    ) {
        if (type == null) {
            throw new IllegalArgumentException("Tipe pesan tidak boleh null.");
        }
        this.type = type;
        this.matchId = matchId;
        this.phaseId = phaseId;
        this.requestId = requestId;
        this.fields = fields == null ? new String[0] : fields.clone();
    }

    public MessageType getType() {
        return type;
    }

    public int getMatchId() {
        return matchId;
    }

    public int getPhaseId() {
        return phaseId;
    }

    public int getRequestId() {
        return requestId;
    }

    public String getField(int index) {
        if (index < 0 || index >= fields.length) {
            return null;
        }

        return fields[index];
    }

    public String[] getFields() {
        return fields.clone();
    }

    public String toLine() {
        return "v1|"
                + type.name() + "|"
                + matchId + "|"
                + phaseId + "|"
                + requestId + "|"
                + ProtocolParser.encodeFields(fields);
    }
}