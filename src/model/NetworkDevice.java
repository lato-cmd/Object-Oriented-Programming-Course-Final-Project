package model;

import model.AssetEnums.AssetStatus;
import model.AssetEnums.Condition;

/**
 * Concrete Asset subclass representing borrowable networking equipment
 * (routers, switches, access points, and cables) at
 * Shaggar Institute of Technology (SIT).
 *
 * Package: model
 * Group: Electrical Group 3 (CS 2010)
 */
public class NetworkDevice extends Asset {

    public static final String TYPE_TAG = "NETWORK_DEVICE";
    public static final String CATEGORY = "Network Device";
    public static final int MAX_LOAN_DAYS = 2;

    private String deviceType;     // e.g., "Router", "Switch", "Access Point", "Ethernet Cable"
    private int portCount;         // 0 is valid for cables/adapters without switch ports
    private String bandwidthSpec;  // e.g., "1 Gbps", "Cat6 / 10 Gbps", "Dual-Band Wi-Fi 6"

    /**
     * Full constructor used when specifying an initial status or reloading from storage.
     */
    public NetworkDevice(String assetId,
                         String name,
                         String location,
                         Condition condition,
                         AssetStatus status,
                         String deviceType,
                         int portCount,
                         String bandwidthSpec) {
        super(assetId, name, CATEGORY, location, condition, status);
        this.deviceType = requireNonBlank(deviceType, "Device type");
        this.portCount = validatePortCount(portCount);
        this.bandwidthSpec = requireNonBlank(bandwidthSpec, "Bandwidth / spec");
    }

    /**
     * Convenience constructor for registering a new network device (defaults to AVAILABLE,
     * unless its condition is non-borrowable, in which case Asset sets UNDER_MAINTENANCE).
     */
    public NetworkDevice(String assetId,
                         String name,
                         String location,
                         Condition condition,
                         String deviceType,
                         int portCount,
                         String bandwidthSpec) {
        this(assetId, name, location, condition, AssetStatus.AVAILABLE,
                deviceType, portCount, bandwidthSpec);
    }

    // -------------------------------------------------------------------------
    // Polymorphic overrides from Asset
    // -------------------------------------------------------------------------

    @Override
    public int getMaxLoanDays() {
        return MAX_LOAN_DAYS;
    }

    @Override
    public String getAssetDetails() {
        String portsDisplay = (portCount == 0) ? "N/A" : String.valueOf(portCount);
        return String.format(
                "%s | %s | Type: %s | Ports: %s | Spec: %s | Location: %s | Condition: %s | Status: %s | Max Loan: %d days",
                getAssetId(),
                getName(),
                deviceType,
                portsDisplay,
                bandwidthSpec,
                getLocation(),
                getCondition().getDisplayName(),
                getStatus().getDisplayName(),
                getMaxLoanDays()
        );
    }

    /**
     * Pipe-delimited format (10 fields):
     * NETWORK_DEVICE|assetId|name|category|location|CONDITION|STATUS|deviceType|portCount|bandwidthSpec
     */
    @Override
    public String toFileString() {
        return String.join(
                FIELD_DELIMITER,
                TYPE_TAG,
                toBaseFileString(),
                cleanField(deviceType),
                String.valueOf(portCount),
                cleanField(bandwidthSpec)
        );
    }

    /**
     * Reconstructs a NetworkDevice object from a split pipe-delimited line.
     */
    public static NetworkDevice fromFileParts(String[] parts) {
        if (parts == null || parts.length != 10) {
            throw new IllegalArgumentException(
                    "Invalid NetworkDevice record: expected 10 fields, found "
                            + (parts == null ? 0 : parts.length) + "."
            );
        }
        String assetId = parts[1];
        String name = parts[2];
        // parts[3] is category ("Network Device"), enforced by the constructor
        String location = parts[4];
        Condition condition = Condition.fromString(parts[5]);
        AssetStatus status = AssetStatus.fromString(parts[6]);
        String deviceType = parts[7];

        int portCount;
        try {
            portCount = Integer.parseInt(parts[8].trim());
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException(
                    "Invalid port count for network device " + assetId + ": " + parts[8]
            );
        }

        String bandwidthSpec = parts[9];

        return new NetworkDevice(assetId, name, location, condition, status,
                deviceType, portCount, bandwidthSpec);
    }

    // -------------------------------------------------------------------------
    // Getters and validated setters
    // -------------------------------------------------------------------------

    public String getDeviceType() {
        return deviceType;
    }

    public void setDeviceType(String deviceType) {
        this.deviceType = requireNonBlank(deviceType, "Device type");
    }

    public int getPortCount() {
        return portCount;
    }

    public void setPortCount(int portCount) {
        this.portCount = validatePortCount(portCount);
    }

    public String getBandwidthSpec() {
        return bandwidthSpec;
    }

    public void setBandwidthSpec(String bandwidthSpec) {
        this.bandwidthSpec = requireNonBlank(bandwidthSpec, "Bandwidth / spec");
    }

    // -------------------------------------------------------------------------
    // Internal validation helper
    // -------------------------------------------------------------------------

    private static int validatePortCount(int portCount) {
        if (portCount < 0) {
            throw new IllegalArgumentException("Port count cannot be negative.");
        }
        return portCount;
    }
}
