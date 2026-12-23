package model;

import model.AssetEnums.AssetStatus;
import model.AssetEnums.Condition;

/** A projector. Extends Asset and adds display specs. */
public class Projector extends Asset {

    private int lumens;
    private String resolution;   // e.g. "1920x1080"
    private String cableType;    // e.g. "HDMI"

    // New projector: starts as Available. Category is always "Projector".
    public Projector(String assetID, String name, String location, Condition condition,
                     int lumens, String resolution, String cableType) {
        this(assetID, name, location, condition, AssetStatus.AVAILABLE,
                lumens, resolution, cableType);
    }

    // Projector loaded from file (availability already known)
    public Projector(String assetID, String name, String location, Condition condition,
                     AssetStatus availability, int lumens, String resolution, String cableType) {
        super(assetID, name, "Projector", location, condition, availability);
        setLumens(lumens);
        setResolution(resolution);
        setCableType(cableType);
    }

    public int getLumens() {
        return lumens;
    }

    public String getResolution() {
        return resolution;
    }

    public String getCableType() {
        return cableType;
    }

    public void setLumens(int lumens) {
        if (lumens <= 0) {
            throw new IllegalArgumentException("Lumens must be greater than 0.");
        }
        this.lumens = lumens;
    }

    public void setResolution(String resolution) {
        if (resolution == null || resolution.trim().isEmpty()) {
            throw new IllegalArgumentException("Resolution cannot be empty.");
        }
        this.resolution = resolution.trim();
    }

    public void setCableType(String cableType) {
        if (cableType == null || cableType.trim().isEmpty()) {
            throw new IllegalArgumentException("Cable type cannot be empty.");
        }
        this.cableType = cableType.trim();
    }

    // Projectors are borrowed for a short time: 3 days
    @Override
    public int getMaxLoanDays() {
        return 3;
    }

    @Override
    public String getAssetDetails() {
        return "Projector: " + getName()
                + " | Lumens: " + lumens
                + " | Resolution: " + resolution
                + " | Cable: " + cableType
                + " | Max loan: " + getMaxLoanDays() + " days";
    }

    // Base CSV + projector specs
    @Override
    public String toCSV() {
        return super.toCSV() + "," + lumens + "," + User.clean(resolution) + "," + User.clean(cableType);
    }
}
