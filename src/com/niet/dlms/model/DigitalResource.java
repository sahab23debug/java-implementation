package com.niet.dlms.model;

import java.io.Serializable;

/**
 * Represents a digital study asset (e-book, journal, or lecture notes).
 */
public class DigitalResource implements Serializable {
    private static final long serialVersionUID = 1L;

    private String resourceId;
    private String title;
    private String author;
    private String category;
    private String resourceType;
    private String accessUrl;

    public DigitalResource(String resourceId, String title, String author, String category,
                           String resourceType, String accessUrl) {
        this.resourceId = resourceId;
        this.title = title;
        this.author = author;
        this.category = category;
        this.resourceType = resourceType;
        this.accessUrl = accessUrl;
    }

    public String getResourceId() {
        return resourceId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getAuthor() {
        return author;
    }

    public void setAuthor(String author) {
        this.author = author;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getResourceType() {
        return resourceType;
    }

    public void setResourceType(String resourceType) {
        this.resourceType = resourceType;
    }

    public String getAccessUrl() {
        return accessUrl;
    }

    public void setAccessUrl(String accessUrl) {
        this.accessUrl = accessUrl;
    }
}
