package model;

import model.AssetEnums.AssetStatus;
import model.AssetEnums.Condition;

public abstract class Asset {
    private final String AssetID;
    private String name;
    private final String Category;
    private String Location;
    private Condition condition;
    private AssetStatus availability;

    Asset(String AssetID, String name, String Category,String Location,Condition condition , AssetStatus availability){
        this.AssetID = AssetID;
        this.name = name;
        this.Category = Category;
        this.Location = Location;
        this.availability = availability;
        this.condition = condition;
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
    public abstract String getAssetDetails();

    public boolean isAvailable() {
        if (availability == AssetStatus.AVAILABLE && !(condition == Condition.DAMAGED)) {
            return true;}
        else{
            return false;
        }
    }

    public void markAsCheckedOut() {
        if (availability == AssetStatus.AVAILABLE) {
            availability = AssetStatus.ON_LOAN;
        } else {
            System.out.println("Asset is not available.");
        }
    }
    public void markAsReturned(Condition newCondition) {
        if (availability == AssetStatus.ON_LOAN) {
            availability = AssetStatus.AVAILABLE;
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
    public AssetStatus getAvailability(){
        return availability;
    }
    public void setAvailability(AssetStatus availability){
        this.availability = availability;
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
                User.clean(name) + "," +
                Category + "," +
                User.clean(Location) + "," +
                condition + "," +
                availability;
    }
    @Override
    public String toString() {
        return AssetID + " - " + name + "-" + Category+ " [" + availability + "]" ;
    }
}
