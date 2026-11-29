package service;

import java.util.ArrayList;
import java.util.List;

import model.Asset;
import model.AssetEnums.Condition;

// keeps the list of all assets and handles adding, editing, removing and searching
public class AssetManager {

    // the inventory is small here, but the arraylist is fine 
    private final List<Asset> assets;

    public AssetManager() {
        this.assets = new ArrayList<>();
    }

    public AssetManager(List<Asset> initialAssets) {
        this.assets = new ArrayList<>(initialAssets);
    }

    // Add / remove / update

    // IDs have to be unique
    public void addAsset(Asset asset) {
        if (asset == null) {
            throw new IllegalArgumentException("Asset cannot be null.");
        }
        if (getAssetById(asset.getAssetID()) != null) {
            throw new IllegalArgumentException("Asset ID already exists: " + asset.getAssetID());
        }
        assets.add(asset);
    }

    // returns false if the ID doesnt exist
    public boolean removeAsset(String assetId) {
        Asset a = getAssetById(assetId);
        if (a == null) {
            return false;
        }
        if (a.getAvailability().name().equals("ON_LOAN")) {
            throw new IllegalStateException("Can't remove an asset that is on loan.");
        }
        return assets.remove(a);
    }

    // blank or null values are ignored, so we can update just one field
    public boolean updateAsset(String assetId, String newName, String newLocation, Condition newCondition) {
        Asset a = getAssetById(assetId);
        if (a == null) {
            return false;
        }
        if (newName != null && !newName.isBlank()) {
            a.setName(newName.trim());
        }
        if (newLocation != null && !newLocation.isBlank()) {
            a.setLocation(newLocation.trim());
        }
        if (newCondition != null) {
            a.setCondition(newCondition);
        }
        return true;
    }

    // Lookup

    // null if not found
    public Asset getAssetById(String assetId) {
        for (Asset a : assets) {
            if (a.getAssetID().equalsIgnoreCase(assetId)) {
                return a;
            }
        }
        return null;
    }

    // returns a copy so outside code can't mess with our list
    public List<Asset> getAllAssets() {
        return new ArrayList<>(assets);
    }

    public int size() {
        return assets.size();
    }

    // Search and filter

    // matches part of the name or ID, ignoring case
    public List<Asset> searchByName(String keyword) {
        List<Asset> result = new ArrayList<>();
        String k = keyword == null ? "" : keyword.trim().toLowerCase();
        for (Asset a : assets) {
            if (a.getName().toLowerCase().contains(k) || a.getAssetID().toLowerCase().contains(k)) {
                result.add(a);
            }
        }
        return result;
    }

    public List<Asset> filterByCategory(String category) {
        List<Asset> result = new ArrayList<>();
        for (Asset a : assets) {
            if (a.getCategory().equalsIgnoreCase(category)) {
                result.add(a);
            }
        }
        return result;
    }

    public List<Asset> filterByLocation(String location) {
        List<Asset> result = new ArrayList<>();
        for (Asset a : assets) {
            if (a.getLocation().equalsIgnoreCase(location)) {
                result.add(a);
            }
        }
        return result;
    }

    // status like "AVAILABLE", "ON_LOAN" or "UNDER_MAINTENANCE"
    public List<Asset> filterByStatus(String status) {
        List<Asset> result = new ArrayList<>();
        for (Asset a : assets) {
            if (a.getAvailability().name().equalsIgnoreCase(status)) {
                result.add(a);
            }
        }
        return result;
    }

    // only things that can be borrowed right now
    public List<Asset> getAvailableAssets() {
        List<Asset> result = new ArrayList<>();
        for (Asset a : assets) {
            if (a.isAvailable()) {
                result.add(a);
            }
        }
        return result;
    }
}
