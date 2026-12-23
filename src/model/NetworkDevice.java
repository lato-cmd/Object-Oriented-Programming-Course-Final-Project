package model;

import model.AssetEnums.AssetStatus;
import model.AssetEnums.Condition;

/** A network device such as a router, switch or cable. */
public class NetworkDevice extends Asset {

    private String deviceType;   // "Router", "Switch" or "Cable"
    private String brand;
    private int portCount;       // use 0 for items without ports (e.g. a cable)

    // New network device: starts as Available. Category is always "Network Device".
    public NetworkDevice(String assetID, String name, String location, Condition condition,
                         String deviceType, String brand, int portCount) {
        this(assetID, name, location, condition, AssetStatus.AVAILABLE,
                deviceType, brand, portCount);
    }

    // Network device loaded from file (availability already known)
    public NetworkDevice(String assetID, String name, String location, Condition condition,
                         AssetStatus availability, String deviceType, String brand, int portCount) {
        super(assetID, name, "Network Device", location, condition, availability);
        setDeviceType(deviceType);
        setBrand(brand);
        setPortCount(portCount);
    }

    public String getDeviceType() {
        return deviceType;
    }

    public String getBrand() {
        return brand;
    }

    public int getPortCount() {
        return portCount;
    }

    public void setDeviceType(String deviceType) {
        if (deviceType == null || deviceType.trim().isEmpty()) {
            throw new IllegalArgumentException("Device type cannot be empty.");
        }
        this.deviceType = deviceType.trim();
    }

    public void setBrand(String brand) {
        if (brand == null || brand.trim().isEmpty()) {
            throw new IllegalArgumentException("Brand cannot be empty.");
        }
        this.brand = brand.trim();
    }

    public void setPortCount(int portCount) {
        if (portCount < 0) {
            throw new IllegalArgumentException("Port count cannot be negative.");
        }
        this.portCount = portCount;
    }

    // Cables can be borrowed longer than routers/switches
    @Override
    public int getMaxLoanDays() {
        if (deviceType.equalsIgnoreCase("Cable")) {
            return 14;
        }
        return 5;
    }

    @Override
    public String getAssetDetails() {
        return deviceType + ": " + getName()
                + " | Brand: " + brand
                + " | Ports: " + portCount
                + " | Max loan: " + getMaxLoanDays() + " days";
    }

    // Base CSV + network device specs
    @Override
    public String toCSV() {
        return super.toCSV() + "," + User.clean(deviceType) + "," + User.clean(brand) + "," + portCount;
    }
}
