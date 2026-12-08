package Models;

import java.time.LocalDateTime;

public class Book {
    private String bookId;
    private String title;
    private String categoryId;
    private String secondaryCategoryId;
    private String publisherId;
    private Integer publicationYear;
    private Integer minReaderAge;
    private int availableCopies;
    private int totalCopies;
    private int borrowedCopies;
    private int borrowerCount;
    private String status;
    private String description;
    private String authorNames;
    private String categoryName;
    private String secondaryCategoryName;
    private String publisherName;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Book() {
    }

    public Book(String bookId, String title, String categoryId, String secondaryCategoryId,
            String publisherId, Integer publicationYear, Integer minReaderAge, String status, String description,
            LocalDateTime createdAt, LocalDateTime updatedAt) {
        this.bookId = bookId;
        this.title = title;
        this.categoryId = categoryId;
        this.secondaryCategoryId = secondaryCategoryId;
        this.publisherId = publisherId;
        this.publicationYear = publicationYear;
        this.minReaderAge = minReaderAge;
        this.status = status;
        this.description = description;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public String getBookId() {
        return bookId;
    }

    public void setBookId(String bookId) {
        this.bookId = bookId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(String categoryId) {
        this.categoryId = categoryId;
    }

    public String getSecondaryCategoryId() {
        return secondaryCategoryId;
    }

    public void setSecondaryCategoryId(String secondaryCategoryId) {
        this.secondaryCategoryId = secondaryCategoryId;
    }

    public String getPublisherId() {
        return publisherId;
    }

    public void setPublisherId(String publisherId) {
        this.publisherId = publisherId;
    }

    public Integer getPublicationYear() {
        return publicationYear;
    }

    public void setPublicationYear(Integer publicationYear) {
        this.publicationYear = publicationYear;
    }

    public Integer getMinReaderAge() {
        return minReaderAge;
    }

    public void setMinReaderAge(Integer minReaderAge) {
        this.minReaderAge = minReaderAge;
    }

    public int getAvailableCopies() {
        return availableCopies;
    }

    public void setAvailableCopies(int availableCopies) {
        this.availableCopies = availableCopies;
    }

    public int getTotalCopies() {
        return totalCopies;
    }

    public void setTotalCopies(int totalCopies) {
        this.totalCopies = totalCopies;
    }

    public int getBorrowedCopies() {
        return borrowedCopies;
    }

    public void setBorrowedCopies(int borrowedCopies) {
        this.borrowedCopies = borrowedCopies;
    }

    public int getBorrowerCount() {
        return borrowerCount;
    }

    public void setBorrowerCount(int borrowerCount) {
        this.borrowerCount = borrowerCount;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getAuthorNames() {
        return authorNames;
    }

    public void setAuthorNames(String authorNames) {
        this.authorNames = authorNames;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public void setCategoryName(String categoryName) {
        this.categoryName = categoryName;
    }

    public String getSecondaryCategoryName() {
        return secondaryCategoryName;
    }

    public void setSecondaryCategoryName(String secondaryCategoryName) {
        this.secondaryCategoryName = secondaryCategoryName;
    }

    public String getPublisherName() {
        return publisherName;
    }

    public void setPublisherName(String publisherName) {
        this.publisherName = publisherName;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
