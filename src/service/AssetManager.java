package service;

import model.Asset;
import model.AssetEnums.AssetStatus;
import model.AssetEnums.Condition;
import model.Laptop;
import model.NetworkDevice;
import model.Tablet;
import util.ValidationUtil;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;

/**
 * Manages the IT equipment catalog for the Shaggar Institute of Technology (SIT)
 * IT Asset Checkout System: CRUD operations, maintenance state transitions,
 * search/filtering, and dashboard summary counts.
 *
 * Package: service
 * Group: Electrical Group 3 (CS 2010)
 */
public class AssetManager {

    // Default SIT lab/room options surfaced in UI dropdowns even before new items are added
    private static final List<String> DEFAULT_LOCATIONS = Collections.unmodifiableList(Arrays.asList(
            "Electrical Engineering Lab",
            "CS Programming Lab",
            "Digital Logic Lab",
            "Networking Lab",
            "Electronics Workshop"
    ));

    private final List<Asset> assets;
    private final FileStorageManager storageManager;

    public AssetManager(List<Asset> assets, FileStorageManager storageManager) {
        Objects.requireNonNull(assets, "Assets list cannot be null.");
        this.storageManager = Objects.requireNonNull(storageManager, "Storage manager cannot be null.");
        // Wrap in a new ArrayList so external code cannot mutate the list directly,
        // while keeping the exact same Asset object references shared with LoanRecords.
        this.assets = new ArrayList<>(assets);
    }

    // -------------------------------------------------------------------------
    // CRUD operations (persist immediately with rollback on I/O failure)
    // -------------------------------------------------------------------------

    /**
     * Adds a new asset after checking ID format and uniqueness, then saves assets.csv.
     */
    public synchronized void addAsset(Asset asset) throws IOException {
        Objects.requireNonNull(asset, "Asset cannot be null.");
        ValidationUtil.validateAssetId(asset.getAssetId());

        if (exists(asset.getAssetId())) {
            throw new IllegalArgumentException(
                    "An asset with ID '" + asset.getAssetId() + "' already exists."
            );
        }

        assets.add(asset);
        try {
            storageManager.saveAssets(assets);
        } catch (IOException ex) {
            assets.remove(assets.size() - 1);
            throw ex;
        }
    }

    /**
     * Updates base attributes on the existing Asset object in place so any
     * LoanRecord referencing it continues pointing to live data.
     */
    public synchronized void updateAssetDetails(String assetId,
                                                String name,
                                                String location,
                                                Condition condition) throws IOException {
        Asset target = requireAssetById(assetId);
        Objects.requireNonNull(condition, "Condition cannot be null.");

        String prevName = target.getName();
        String prevLocation = target.getLocation();
        Condition prevCondition = target.getCondition();
        AssetStatus prevStatus = target.getStatus();

        // Validate and apply updates (Asset.setCondition auto-moves damaged idle items to maintenance)
        target.setName(name);
        target.setLocation(location);
        target.setCondition(condition);

        try {
            storageManager.saveAssets(assets);
        } catch (IOException ex) {
            target.setName(prevName);
            target.setLocation(prevLocation);
            target.setCondition(prevCondition);
            restoreStatus(target, prevStatus);
            throw ex;
        }
    }

    /**
     * Updates Laptop-specific specs in place and persists assets.csv.
     */
    public synchronized void updateLaptopSpecs(String assetId,
                                               int ramGb,
                                               String operatingSystem) throws IOException {
        Asset target = requireAssetById(assetId);
        if (!(target instanceof Laptop)) {
            throw new IllegalArgumentException("Asset '" + target.getAssetId() + "' is not a Laptop.");
        }
        Laptop laptop = (Laptop) target;
        int prevRam = laptop.getRamGb();
        String prevOs = laptop.getOperatingSystem();

        laptop.setRamGb(ramGb);
        laptop.setOperatingSystem(operatingSystem);

        try {
            storageManager.saveAssets(assets);
        } catch (IOException ex) {
            laptop.setRamGb(prevRam);
            laptop.setOperatingSystem(prevOs);
            throw ex;
        }
    }

    /**
     * Updates Tablet-specific specs in place and persists assets.csv.
     */
    public synchronized void updateTabletSpecs(String assetId,
                                               double screenSizeInches,
                                               int storageGb,
                                               boolean stylusIncluded) throws IOException {
        Asset target = requireAssetById(assetId);
        if (!(target instanceof Tablet)) {
            throw new IllegalArgumentException("Asset '" + target.getAssetId() + "' is not a Tablet.");
        }
        Tablet tablet = (Tablet) target;
        double prevSize = tablet.getScreenSizeInches();
        int prevStorage = tablet.getStorageGb();
        boolean prevStylus = tablet.isStylusIncluded();

        tablet.setScreenSizeInches(screenSizeInches);
        tablet.setStorageGb(storageGb);
        tablet.setStylusIncluded(stylusIncluded);

        try {
            storageManager.saveAssets(assets);
        } catch (IOException ex) {
            tablet.setScreenSizeInches(prevSize);
            tablet.setStorageGb(prevStorage);
            tablet.setStylusIncluded(prevStylus);
            throw ex;
        }
    }

    /**
     * Updates NetworkDevice-specific specs in place and persists assets.csv.
     */
    public synchronized void updateNetworkDeviceSpecs(String assetId,
                                                      String deviceType,
                                                      int portCount,
                                                      String bandwidthSpec) throws IOException {
        Asset target = requireAssetById(assetId);
        if (!(target instanceof NetworkDevice)) {
            throw new IllegalArgumentException(
                    "Asset '" + target.getAssetId() + "' is not a Network Device."
            );
        }
        NetworkDevice device = (NetworkDevice) target;
        String prevType = device.getDeviceType();
        int prevPorts = device.getPortCount();
        String prevSpec = device.getBandwidthSpec();

        device.setDeviceType(deviceType);
        device.setPortCount(portCount);
        device.setBandwidthSpec(bandwidthSpec);

        try {
            storageManager.saveAssets(assets);
        } catch (IOException ex) {
            device.setDeviceType(prevType);
            device.setPortCount(prevPorts);
            device.setBandwidthSpec(prevSpec);
            throw ex;
        }
    }

    /**
     * Moves an idle asset into UNDER_MAINTENANCE and persists assets.csv.
     */
    public synchronized void sendToMaintenance(String assetId) throws IOException {
        Asset target = requireAssetById(assetId);
        AssetStatus prevStatus = target.getStatus();

        target.markUnderMaintenance();
        try {
            storageManager.saveAssets(assets);
        } catch (IOException ex) {
            restoreStatus(target, prevStatus);
            throw ex;
        }
    }

    /**
     * Returns an asset from maintenance back to AVAILABLE with an updated
     * borrowable condition (NEW, GOOD, or FAIR), then persists assets.csv.
     */
    public synchronized void returnFromMaintenance(String assetId,
                                                   Condition repairedCondition) throws IOException {
        Asset target = requireAssetById(assetId);
        Objects.requireNonNull(repairedCondition, "Repaired condition cannot be null.");

        if (target.getStatus() == AssetStatus.ON_LOAN) {
            throw new IllegalStateException(
                    "Asset " + target.getAssetId() + " must be returned before clearing maintenance."
            );
        }
        if (!repairedCondition.isBorrowable()) {
            throw new IllegalArgumentException(
                    "Cannot mark asset available with condition " + repairedCondition.getDisplayName() + "."
            );
        }

        Condition prevCondition = target.getCondition();
        AssetStatus prevStatus = target.getStatus();

        target.setCondition(repairedCondition);
        target.markAvailable();

        try {
            storageManager.saveAssets(assets);
        } catch (IOException ex) {
            target.setCondition(prevCondition);
            restoreStatus(target, prevStatus);
            throw ex;
        }
    }

    /**
     * Removes an asset from the catalog if it is not currently on loan.
     * Note: callers should also verify via CheckoutManager that no historical
     * LoanRecord references this assetId before deleting, so loans.csv stays
     * referentially intact across restarts.
     */
    public synchronized void removeAsset(String assetId) throws IOException {
        Asset target = requireAssetById(assetId);
        if (target.getStatus() == AssetStatus.ON_LOAN) {
            throw new IllegalStateException(
                    "Cannot remove asset " + target.getAssetId() + " while it is currently on loan."
            );
        }

        int index = assets.indexOf(target);
        assets.remove(index);
        try {
            storageManager.saveAssets(assets);
        } catch (IOException ex) {
            assets.add(index, target);
            throw ex;
        }
    }

    /**
     * Persists the current in-memory catalog to assets.csv.
     * Called by CheckoutManager after checkout and return state transitions.
     */
    public synchronized void saveAllAssets() throws IOException {
        storageManager.saveAssets(assets);
    }

    // -------------------------------------------------------------------------
    // Lookup, search & multi-criteria filtering
    // -------------------------------------------------------------------------

    /**
     * Returns an unmodifiable snapshot of all assets in the catalog.
     */
    public synchronized List<Asset> getAllAssets() {
        return Collections.unmodifiableList(new ArrayList<>(assets));
    }

    public synchronized Asset findById(String assetId) {
        if (assetId == null || assetId.trim().isEmpty()) {
            return null;
        }
        String normalized = assetId.trim();
        for (Asset asset : assets) {
            if (asset.getAssetId().equalsIgnoreCase(normalized)) {
                return asset;
            }
        }
        return null;
    }

    public synchronized Asset requireAssetById(String assetId) {
        String normalized = ValidationUtil.requireNonBlank(assetId, "Asset ID");
        Asset found = findById(normalized);
        if (found == null) {
            throw new IllegalArgumentException("No asset found with ID '" + normalized + "'.");
        }
        return found;
    }

    public synchronized boolean exists(String assetId) {
        return findById(assetId) != null;
    }

    public synchronized List<Asset> getAvailableAssets() {
        List<Asset> available = new ArrayList<>();
        for (Asset asset : assets) {
            if (asset.isAvailableForCheckout()) {
                available.add(asset);
            }
        }
        return available;
    }

    /**
     * Searches across asset ID, name, category, location, and technical details.
     */
    public synchronized List<Asset> searchAssets(String query) {
        return filterAssets(query, null, null, null);
    }

    /**
     * Filters assets by optional search text, category, location, and status.
     * Passing null, blank text, or "All" disables that individual filter.
     */
    public synchronized List<Asset> filterAssets(String searchQuery,
                                                 String category,
                                                 String location,
                                                 AssetStatus status) {
        String queryLower = normalizeFilterValue(searchQuery);
        String categoryFilter = normalizeFilterValue(category);
        String locationFilter = normalizeFilterValue(location);

        List<Asset> matches = new ArrayList<>();
        for (Asset asset : assets) {
            if (status != null && asset.getStatus() != status) {
                continue;
            }
            if (categoryFilter != null && !asset.getCategory().equalsIgnoreCase(categoryFilter)) {
                continue;
            }
            if (locationFilter != null && !asset.getLocation().equalsIgnoreCase(locationFilter)) {
                continue;
            }
            if (queryLower != null && !matchesQuery(asset, queryLower)) {
                continue;
            }
            matches.add(asset);
        }
        return matches;
    }

    // -------------------------------------------------------------------------
    // Dropdown helpers, ID generation & dashboard summary counts
    // -------------------------------------------------------------------------

    /**
     * Returns sorted distinct categories for Swing filter dropdowns.
     */
    public synchronized List<String> getDistinctCategories() {
        Set<String> categories = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        categories.add(Laptop.CATEGORY);
        categories.add(Tablet.CATEGORY);
        categories.add(NetworkDevice.CATEGORY);
        for (Asset asset : assets) {
            categories.add(asset.getCategory());
        }
        return new ArrayList<>(categories);
    }

    /**
     * Returns sorted distinct SIT lab locations for Swing filter and form dropdowns.
     */
    public synchronized List<String> getDistinctLocations() {
        Set<String> locations = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        locations.addAll(DEFAULT_LOCATIONS);
        for (Asset asset : assets) {
            locations.add(asset.getLocation());
        }
        return new ArrayList<>(locations);
    }

    /**
     * Generates the next sequential ID for a prefix (e.g., "LAP" -> "LAP-004").
     */
    public synchronized String generateNextAssetId(String prefix) {
        String cleanPrefix = ValidationUtil.requireNonBlank(prefix, "Asset ID prefix")
                .toUpperCase(Locale.US);
        String marker = cleanPrefix + "-";
        int maxNumber = 0;

        for (Asset asset : assets) {
            String id = asset.getAssetId().toUpperCase(Locale.US);
            if (!id.startsWith(marker)) {
                continue;
            }
            String suffix = id.substring(marker.length());
            try {
                int parsed = Integer.parseInt(suffix);
                if (parsed > maxNumber) {
                    maxNumber = parsed;
                }
            } catch (NumberFormatException ignored) {
                // Skip non-numeric custom suffixes
            }
        }
        return String.format(Locale.US, "%s-%03d", cleanPrefix, maxNumber + 1);
    }

    public synchronized int getTotalCount() {
        return assets.size();
    }

    public synchronized int getStatusCount(AssetStatus status) {
        Objects.requireNonNull(status, "Status cannot be null.");
        int count = 0;
        for (Asset asset : assets) {
            if (asset.getStatus() == status) {
                count++;
            }
        }
        return count;
    }

    public synchronized int getAvailableCount() {
        return getStatusCount(AssetStatus.AVAILABLE);
    }

    public synchronized int getOnLoanCount() {
        return getStatusCount(AssetStatus.ON_LOAN);
    }

    public synchronized int getMaintenanceCount() {
        return getStatusCount(AssetStatus.UNDER_MAINTENANCE);
    }

    // -------------------------------------------------------------------------
    // Internal helpers
    // -------------------------------------------------------------------------

    private boolean matchesQuery(Asset asset, String queryLower) {
        return asset.getAssetId().toLowerCase(Locale.US).contains(queryLower)
                || asset.getName().toLowerCase(Locale.US).contains(queryLower)
                || asset.getCategory().toLowerCase(Locale.US).contains(queryLower)
                || asset.getLocation().toLowerCase(Locale.US).contains(queryLower)
                || asset.getAssetDetails().toLowerCase(Locale.US).contains(queryLower);
    }

    private String normalizeFilterValue(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        if (trimmed.isEmpty() || "all".equalsIgnoreCase(trimmed)) {
            return null;
        }
        return trimmed.toLowerCase(Locale.US);
    }

    private void restoreStatus(Asset asset, AssetStatus targetStatus) {
        if (asset.getStatus() == targetStatus) {
            return;
        }
        if (targetStatus == AssetStatus.AVAILABLE && asset.getCondition().isBorrowable()) {
            asset.markAvailable();
        } else if (targetStatus == AssetStatus.UNDER_MAINTENANCE
                && asset.getStatus() != AssetStatus.ON_LOAN) {
            asset.markUnderMaintenance();
        }
    }
}