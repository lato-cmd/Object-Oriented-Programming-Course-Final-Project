package exception;

/**
 * Thrown when a return is attempted for an asset that is not currently
 * checked out, for a loan record that is already closed, or when the
 * loan record does not match the asset's active checkout.
 *
 * Package: exception
 * Group: Electrical Group 3 (CS 2010)
 */
public class InvalidReturnException extends Exception {

    private static final long serialVersionUID = 1L;

    private final String loanId;
    private final String assetId;

    /**
     * Basic constructor accepting a user-friendly error message.
     */
    public InvalidReturnException(String message) {
        this(null, null, message);
    }

    /**
     * Contextual constructor capturing the mismatched or closed loan ID
     * and the target asset ID.
     */
    public InvalidReturnException(String loanId, String assetId, String message) {
        super(message);
        this.loanId = loanId;
        this.assetId = assetId;
    }

    /**
     * Constructor for wrapping an underlying cause if needed.
     */
    public InvalidReturnException(String message, Throwable cause) {
        super(message, cause);
        this.loanId = null;
        this.assetId = null;
    }

    public String getLoanId() {
        return loanId;
    }

    public String getAssetId() {
        return assetId;
    }
}