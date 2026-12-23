package model;

import model.AssetEnums.AssetStatus;
import model.AssetEnums.Condition;

public class Laptop extends Asset {
    private String processor;
    private int ramGB;
    private int storageGB;
    private String operatingSystem;

    // Constructor matching Asset's current parameters + Laptop-specific fields
    public Laptop(String assetID, String name, String location, Condition condition,
                  AssetStatus availability, String processor, int ramGB,
                  int storageGB, String operatingSystem) {
        super(assetID, name, "Laptop", location, condition, availability);
        this.processor = processor;
        this.ramGB = ramGB;
        this.storageGB = storageGB;
        this.operatingSystem = operatingSystem;
    }

    // Overloaded convenience constructor for newly added laptops (defaults to NEW & Available)
    public Laptop(String assetID, String name, String location,
                  String processor, int ramGB, int storageGB, String operatingSystem) {
        this(assetID, name, location, Condition.NEW, AssetStatus.AVAILABLE,
                processor, ramGB, storageGB, operatingSystem);
    }

    @Override
    public int getMaxLoanDays() {
        return 7; // Laptops can be checked out for up to 7 days
    }

    @Override
    public String getAssetDetails() {
        return "Laptop Details -> ID: " + getAssetID() +
                " | Model: " + getName() +
                " | Specs: " + processor + ", " + ramGB + "GB RAM, " + storageGB + "GB Storage (" + operatingSystem + ")" +
                " | Location: " + getLocation() +
                " | Condition: " + getCondition() +
                " | Status: " + getAvailability() +
                " | Max Loan: " + getMaxLoanDays() + " days";
    }

    // Getters and Setters for Laptop-specific attributes
    public String getProcessor() {
        return processor;
    }

    public void setProcessor(String processor) {
        this.processor = processor;
    }

    public int getRamGB() {
        return ramGB;
    }

    public void setRamGB(int ramGB) {
        this.ramGB = ramGB;
    }

    public int getStorageGB() {
        return storageGB;
    }

    public void setStorageGB(int storageGB) {
        this.storageGB = storageGB;
    }

    public String getOperatingSystem() {
        return operatingSystem;
    }

    public void setOperatingSystem(String operatingSystem) {
        this.operatingSystem = operatingSystem;
    }

    @Override
    public String toCSV() {
        return super.toCSV() + "," + User.clean(processor) + "," + ramGB + "," + storageGB + "," + User.clean(operatingSystem);
    }
}
