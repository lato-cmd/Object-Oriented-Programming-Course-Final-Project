package model;

import java.time.LocalDate;

public class LoanRecord {
    private final String loanId;
    private final Borrower borrower;
    private final Asset asset;
    private final LocalDate checkoutDate, dueDate;
    private LocalDate returnDate;
    private String conditionNotes = "";

    public LoanRecord(String loanId, Borrower borrower, Asset asset, LocalDate checkoutDate, LocalDate dueDate) {
        this.loanId = loanId;
        this.borrower = borrower;
        this.asset = asset;
        this.checkoutDate = checkoutDate;
        this.dueDate = dueDate;
    }
    public String getLoanId() { return loanId; }
    public Borrower getBorrower() { return borrower; }
    public Asset getAsset() { return asset; }
    public LocalDate getCheckoutDate() { return checkoutDate; }
    public LocalDate getDueDate() { return dueDate; }
    public LocalDate getReturnDate() { return returnDate; }
    public void setReturnDate(LocalDate d) { returnDate = d; }
    public String getConditionNotes() { return conditionNotes; }
    public void setConditionNotes(String notes) { conditionNotes = notes; }
    public boolean isActive() { return returnDate == null; }
    public boolean isOverdue() { return isActive() && LocalDate.now().isAfter(dueDate); }
}
