package exception;

/**
 * Thrown when a borrower attempts to check out an IT asset that is
 * already on loan, under maintenance, or in a non-borrowable condition
 * (such as DAMAGED).
 *
 * Package: exception
 * Group: Electrical Group 3 (CS 2010)
 */
public class AssetUnavailableException extends Exception {

    private static final long serialVersionUID = 1L;

    private final String assetId;
    private final String currentState;

    /**
     * Basic constructor accepting a user-friendly error message.
     */
    public AssetUnavailableException(String message) {
        this(null, null, message);
    }

    /**
     * Contextaaual constructor capturing the unavailable asset ID and its state
     * (e.g., "ON_LOAN", "UNDER_MAINTENANCE", or "DAMAGED").
     */
    public AssetUnavailableException(String assetId, String currentState, String message) {
        super(message);
        this.assetId = assetId;
        this.currentState = currentState;
    }

    /**
     * Constructor for wrapping an underlying cause if needed.
     */
    public AssetUnavailableException(String message, Throwable cause) {
        super(message, cause);
        this.assetId = null;
        this.currentState = null;
    }

    public String getAssetId() {
        return assetId;
    }

    public String getCurrentState() {
        return currentState;
    }
}