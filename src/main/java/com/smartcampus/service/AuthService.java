package com.smartcampus.service;

import com.smartcampus.dao.AdminDAO;
import com.smartcampus.dao.StudentDAO;
import com.smartcampus.model.Admin;
import com.smartcampus.model.AdminRole;
import com.smartcampus.model.Student;
import com.smartcampus.util.PasswordUtil;
import com.smartcampus.util.ValidationException;

import java.sql.SQLException;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Authentication and account lifecycle rules.
 * Validates credentials and input, hashes passwords, creates students and
 * manages super-admin/sub-admin accounts.
 */
public class AuthService {

    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final Pattern MATRIC = Pattern.compile("^[A-Za-z0-9/\\-]{3,20}$");
    private static final Pattern USERNAME = Pattern.compile("^[A-Za-z0-9._\\-]{3,30}$");

    private final StudentDAO studentDAO = new StudentDAO();
    private final AdminDAO adminDAO = new AdminDAO();

    /** Authenticates a student by matric number/email and password. */
    public Student loginStudent(String identifier, String password) throws SQLException, ValidationException {
        if (identifier == null || identifier.isBlank()) {
            throw new ValidationException("Enter your matric number or email address.");
        }
        if (password == null || password.isEmpty()) {
            throw new ValidationException("Enter your password.");
        }
        Optional<Student> student = studentDAO.findByIdentifier(identifier.trim());
        if (student.isEmpty() || !PasswordUtil.verify(password, student.get().password())) {
            throw new ValidationException("Incorrect credentials. Check your details and try again.");
        }
        return student.get();
    }

    /** Authenticates a staff member by username/email and password. */
    public Admin loginAdmin(String identifier, String password) throws SQLException, ValidationException {
        if (identifier == null || identifier.isBlank()) {
            throw new ValidationException("Enter your username or email address.");
        }
        if (password == null || password.isEmpty()) {
            throw new ValidationException("Enter your password.");
        }
        Optional<Admin> admin = adminDAO.findByIdentifier(identifier.trim());
        if (admin.isEmpty() || !PasswordUtil.verify(password, admin.get().password())) {
            throw new ValidationException("Incorrect administrator credentials.");
        }
        return admin.get();
    }

    /**
     * Creates a staff account. The caller must be a signed-in super administrator.
     */
    public Admin createSubAdmin(String fullname, String username, String email,
                                String password, String confirmPassword)
            throws SQLException, ValidationException {
        String cleanName = fullname == null ? "" : fullname.trim().replaceAll("\\s+", " ");
        String cleanUsername = username == null ? "" : username.trim().toLowerCase();
        String cleanEmail = email == null ? "" : email.trim().toLowerCase();

        if (cleanName.length() < 3) {
            throw new ValidationException("Enter the staff member's full name.");
        }
        if (!USERNAME.matcher(cleanUsername).matches()) {
            throw new ValidationException(
                    "Username must be 3-30 letters, digits, dots, underscores or hyphens.");
        }
        if (!EMAIL.matcher(cleanEmail).matches()) {
            throw new ValidationException("Enter a valid staff email address.");
        }
        if (password == null || password.length() < 6) {
            throw new ValidationException("Password must be at least 6 characters.");
        }
        if (password.length() > 72) {
            throw new ValidationException("Password must be 72 characters or fewer.");
        }
        if (!password.equals(confirmPassword)) {
            throw new ValidationException("Passwords do not match.");
        }
        if (adminDAO.usernameExists(cleanUsername)) {
            throw new ValidationException("That username is already in use.");
        }
        if (adminDAO.emailExists(cleanEmail)) {
            throw new ValidationException("That staff email address is already registered.");
        }

        int id = adminDAO.create(cleanUsername, cleanName, cleanEmail,
                PasswordUtil.hash(password), AdminRole.SUB_ADMIN);
        return adminDAO.findById(id).orElseThrow(() ->
                new SQLException("The staff account was created but could not be loaded."));
    }

    /**
     * Validates and creates a student account, returning the stored record.
     */
    public Student register(String fullname, String matricNo, String email, String department,
                            int level, String password, String confirmPassword)
            throws SQLException, ValidationException {
        String cleanName = fullname == null ? "" : fullname.trim().replaceAll("\\s+", " ");
        String cleanMatric = matricNo == null ? "" : matricNo.trim().toUpperCase();
        String cleanEmail = email == null ? "" : email.trim().toLowerCase();
        String cleanDepartment = department == null ? "" : department.trim();

        if (cleanName.length() < 3) {
            throw new ValidationException("Enter your full name (at least 3 characters).");
        }
        if (!MATRIC.matcher(cleanMatric).matches()) {
            throw new ValidationException("Matric number must be 3-20 letters, digits, '/' or '-'.");
        }
        if (!EMAIL.matcher(cleanEmail).matches()) {
            throw new ValidationException("Enter a valid email address.");
        }
        if (cleanDepartment.isEmpty()) {
            throw new ValidationException("Select or enter your department.");
        }
        if (level < 100 || level > 500 || level % 100 != 0) {
            throw new ValidationException("Select a valid level (100-500).");
        }
        if (password == null || password.length() < 6) {
            throw new ValidationException("Password must be at least 6 characters.");
        }
        if (password.length() > 72) {
            throw new ValidationException("Password must be 72 characters or fewer.");
        }
        if (!password.equals(confirmPassword)) {
            throw new ValidationException("Passwords do not match.");
        }
        if (studentDAO.matricExists(cleanMatric)) {
            throw new ValidationException("That matric number is already registered. Try signing in.");
        }
        if (studentDAO.emailExists(cleanEmail)) {
            throw new ValidationException("That email address is already registered. Try signing in.");
        }

        int id = studentDAO.create(cleanMatric, cleanName, cleanEmail, PasswordUtil.hash(password),
                cleanDepartment, level);
        return studentDAO.findById(id).orElseThrow(() ->
                new SQLException("Registration succeeded but the student could not be loaded."));
    }
}
