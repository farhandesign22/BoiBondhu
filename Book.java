package com.boibondhu;

public record Book(int id, int ownerId, String title, String author, String category,
                   String type, double price, String status, String owner, String area) {}
