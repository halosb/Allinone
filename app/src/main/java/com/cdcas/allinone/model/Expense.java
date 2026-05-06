package com.cdcas.allinone.model;

public class Expense {
    private int id;
    private double amount;
    private String note;
    private boolean income;
    private String createdAt;

    public Expense() {}

    public Expense(double amount, String note, boolean income, String createdAt) {
        this.amount = amount;
        this.note = note;
        this.income = income;
        this.createdAt = createdAt;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public double getAmount() { return amount; }
    public void setAmount(double amount) { this.amount = amount; }
    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }
    public boolean isIncome() { return income; }
    public void setIncome(boolean income) { this.income = income; }
    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }
}
