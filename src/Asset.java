public abstract class Asset {
    private final String AssetID;
    private String name;
    private final String Category;
    private String Location;
    private enum Condition {
        NEW, GOOD, FAIR, DAMAGED
    }

    private enum AvailabilityStatus {
        Available, ON_LOAN, UNDER_MAINTENANCE
    }
    private Condition condition;
    private AvailabilityStatus availability;

    Asset(String AssetID, String name, String Category,String Location,Condition condition , AvailabilityStatus availability){
        this.AssetID = AssetID;
        this.name = name;
        this.Category = Category;
        this.Location = Location;
        this.availability = availability;

    }
    /*
    This  abstract method makes each child class to  give their own specific implementation.
    @return it returns a string data type
     */

    public abstract int getMaxLoanDays();
    /*
    This  abstract method makes each child class to  give their own specific implementation.
    @return it returns a string data type
     */
    public abstract String getAsserDetails();

    public boolean isAvailable() {
        if (availability == AvailabilityStatus.Available && !(condition == Condition.DAMAGED)) {
            return true;}
        else{
            return false;
        }
    }

    public void markAsCheckedOut() {
        if (availability == AvailabilityStatus.Available) {
            availability = AvailabilityStatus.ON_LOAN;
        } else {
            System.out.println("Asset is not available.");
        }
    }
    public void markAsReturned(Condition newCondition) {
        if (availability == AvailabilityStatus.ON_LOAN) {
            availability = AvailabilityStatus.Available;
            condition = newCondition;
        } else {
            System.out.println("Asset was not checked out.");
        }
    }
    public String getAssetID(){
        return AssetID;
    }
    public String getName(){
        return name;
    }
    public String getCategory(){
        return Category;
    }
    public String getLocation(){
        return Location;
    }
    public Condition getCondition(){
        return condition;
    }
    public AvailabilityStatus getAvailability(){
        return availability;
    }
    public void setName(String name){
        this.name = name;
    }
    public void setLocation(String Location){
        this.Location = Location;
    }
    public void setCondition(Condition condition){
        this.condition = condition;
    }
    public String toCSV() {
        return AssetID + "," +
                name + "," +
                Category + "," +
                Location + "," +
                condition + "," +
                availability;
    }
    @Override
    public String toString() {
        return AssetID + " - " + name + "-" + Category+ " [" + availability + "]" ;
    }
}
