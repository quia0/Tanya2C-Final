package main;

import config.config;
import java.sql.*;

public class DatabaseTables
{
    
    public static void initializeTables(config conf) {
        try (Connection conn = conf.connectDB();
             Statement stmt = conn.createStatement()) {
            
            // Enable WAL mode for better concurrent access
            stmt.execute("PRAGMA journal_mode=WAL;");
            stmt.execute("PRAGMA busy_timeout=5000;"); // 5 second timeout
            
            // Users table with approval system
            String usersTable = "CREATE TABLE IF NOT EXISTS tbl_users ("
                    + "user_id INTEGER PRIMARY KEY AUTOINCREMENT,"
                    + "username TEXT UNIQUE NOT NULL,"
                    + "password TEXT NOT NULL,"
                    + "full_name TEXT NOT NULL,"
                    + "role TEXT NOT NULL,"
                    + "email TEXT,"
                    + "phone TEXT,"
                    + "is_approved INTEGER DEFAULT 0,"
                    + "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)";
            
            // Patients table
            String patientsTable = "CREATE TABLE IF NOT EXISTS tbl_patients ("
                    + "patient_id INTEGER PRIMARY KEY AUTOINCREMENT,"
                    + "first_name TEXT NOT NULL,"
                    + "last_name TEXT NOT NULL,"
                    + "date_of_birth DATE,"
                    + "gender TEXT,"
                    + "phone TEXT,"
                    + "email TEXT,"
                    + "address TEXT,"
                    + "medical_history TEXT,"
                    + "registered_by INTEGER,"
                    + "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,"
                    + "FOREIGN KEY(registered_by) REFERENCES tbl_users(user_id))";
            
            // Services table
            String servicesTable = "CREATE TABLE IF NOT EXISTS tbl_services ("
                    + "service_id INTEGER PRIMARY KEY AUTOINCREMENT,"
                    + "service_name TEXT NOT NULL,"
                    + "description TEXT,"
                    + "price REAL,"
                    + "duration_minutes INTEGER,"
                    + "created_by INTEGER,"
                    + "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,"
                    + "FOREIGN KEY(created_by) REFERENCES tbl_users(user_id))";
            
            // Appointments table
            String appointmentsTable = "CREATE TABLE IF NOT EXISTS tbl_appointments ("
                    + "appointment_id INTEGER PRIMARY KEY AUTOINCREMENT,"
                    + "patient_id INTEGER NOT NULL,"
                    + "doctor_id INTEGER NOT NULL,"
                    + "service_id INTEGER,"
                    + "appointment_date DATE NOT NULL,"
                    + "appointment_time TEXT NOT NULL,"
                    + "status TEXT DEFAULT 'Scheduled',"
                    + "notes TEXT,"
                    + "created_by INTEGER,"
                    + "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,"
                    + "FOREIGN KEY(patient_id) REFERENCES tbl_patients(patient_id),"
                    + "FOREIGN KEY(doctor_id) REFERENCES tbl_users(user_id),"
                    + "FOREIGN KEY(service_id) REFERENCES tbl_services(service_id),"
                    + "FOREIGN KEY(created_by) REFERENCES tbl_users(user_id))";
            
            stmt.execute(usersTable);
            stmt.execute(patientsTable);
            stmt.execute(servicesTable);
            stmt.execute(appointmentsTable);
            
            System.out.println("Database initialized successfully!");
            
        } catch (SQLException e) {
            System.out.println("Error initializing database: " + e.getMessage());
        }
    }
    
    public static void createDefaultAdmin(config conf) {
        String checkAdmin = "SELECT * FROM tbl_users WHERE role = 'Admin'";
        try (Connection conn = conf.connectDB();
             PreparedStatement pstmt = conn.prepareStatement(checkAdmin);
             ResultSet rs = pstmt.executeQuery()) {
            
            if (!rs.next()) {
                String sql = "INSERT INTO tbl_users (username, password, full_name, role, email, is_approved) VALUES (?, ?, ?, ?, ?, ?)";
                conf.addRecord(sql, "admin", hashPassword("admin123"), "System Administrator", "Admin", "admin@clinic.com", 1);
                System.out.println("Default admin created - Username: admin, Password: admin123");
            }
        } catch (SQLException e) {
            System.out.println("Error checking admin: " + e.getMessage());
        }
    }
    
    // Password hashing method
    private static String hashPassword(String password) {
        try {
            java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-256");
            byte[] hashedBytes = md.digest(password.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            
            StringBuilder hexString = new StringBuilder();
            for (byte b : hashedBytes) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (Exception e) {
            System.out.println("Error hashing password: " + e.getMessage());
            return null;
        }
    }
}