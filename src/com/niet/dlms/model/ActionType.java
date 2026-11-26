package com.niet.dlms.model;

/**
 * Actions subject to role-based access control.
 */
public enum ActionType {
    MANAGE_BOOKS,
    MANAGE_USERS,
    ISSUE_BOOK,
    RETURN_BOOK,
    VIEW_REPORTS,
    EXPORT_CSV,
    MANAGE_DIGITAL_RESOURCES
}
